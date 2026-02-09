import os
import platform
import shutil
import subprocess
import time
import uuid
import threading
import logging
import os

import cv2

from ultralytics.utils.plotting import colors, Annotator
from util.myutils import create_output_dirs, setup_rtsp_streams, send_json_record,send_json_box_record
from util.model_loader import load_models, prepare_image, detect_objects
from util.createbox import plot_one_box,plot_frame_box
from util.uploader import initialize_minio_client, setup_minio_bucket, upload_to_minio
from util.videoUtil import StreamProcessor
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# 初始化 MinIO 客户端
minio_client = initialize_minio_client()
setup_minio_bucket(minio_client)
create_output_dirs()

# 处理平台兼容性
plt = platform.system()
if plt == 'Windows':
    import pathlib
    pathlib.PosixPath = pathlib.WindowsPath

def save_frames_to_disk(frames, temp_dir):
    if not os.path.exists(temp_dir):
        os.makedirs(temp_dir)
    for idx, frame in enumerate(frames):
        cv2.imwrite(os.path.join(temp_dir, f"frame_{idx:04d}.png"), frame)
def cleanup_temp_files(temp_dir):
    if os.path.exists(temp_dir):
        shutil.rmtree(temp_dir)

def process_video_stream_with_streamprocessor(name, rtsp_url, zlm_url, model_paths, stop_event, taskId):
    """
    使用StreamProcessor处理视频流的主要函数，优先使用ZLM流
    
    Args:
        name: 处理任务名称
        rtsp_url: 摄像头原始RTSP流地址
        zlm_url: ZLMediaKit播放地址
        model_paths: 模型路径列表
        stop_event: 停止事件
        taskId: 任务ID
    """
    logging.info(f"[{taskId}] 开始处理视频流任务(使用StreamProcessor): {name}")
    logging.info(f"[{taskId}] RTSP地址: {rtsp_url}")
    logging.info(f"[{taskId}] ZLM地址: {zlm_url}")
    logging.info(f"[{taskId}] 使用模型数量: {len(model_paths)}")
    logging.info(f"[{taskId}] 模型路径: {model_paths}")

    # 加载模型
    logging.info(f"[{taskId}] 正在加载AI模型...")
    models, device, imgsz = load_models(model_paths)
    logging.info(f"[{taskId}] 模型加载完成，设备: {device}")
    
    # 记录每个模型的信息
    for i, model in enumerate(models):
        logging.info(f"[{taskId}] 模型 {i+1}: {model.names if hasattr(model, 'names') else 'Unknown'}")

    # 初始化StreamProcessor
    logging.info(f"[{taskId}] 正在初始化StreamProcessor...")
    stream_processor = StreamProcessor(
        zlm_url=zlm_url,
        camera_url=rtsp_url,
        frame_queue_size=100,
        reconnect_interval=5,
        proxy_retry_delay=30,
        frame_timeout=20,
        frame_skip=0
    )
    
    # 启动流处理器
    if not stream_processor.start():
        logging.error(f"[{taskId}] StreamProcessor启动失败!")
        return
    
    logging.info(f"[{taskId}] StreamProcessor初始化成功")
    
    # 初始化参数
    buffer_frames = []
    recording = False
    frame_count = 0
    first_detected_frame = None
    detection_history = []  # 记录检测历史
    frame_index = 0  # 帧索引计数器
    
    logging.info(f"[{taskId}] 参数初始化完成")
    logging.info(f"[{taskId}] 开始处理视频流...")

    # 创建临时帧存储目录
    temp_dir = "temp_frames"
    if not os.path.exists(temp_dir):
        os.makedirs(temp_dir)
        logging.info(f"[{taskId}] 创建临时目录: {temp_dir}")

    # 主循环，处理视频流直到停止事件触发
    while not stop_event.is_set():
        # 从StreamProcessor获取帧
        frame_data, timestamp = stream_processor.get_frame(block=True, timeout=1.0)
        
        if frame_data is None:
            logging.warning(f"[{taskId}] 未能获取到帧数据，继续等待...")
            continue
            
        frame = frame_data.copy()
        frame_index += 1
        
        # 对每个模型，准备图像并进行对象检测
        detected = False
        current_detections = []  # 当前帧的检测结果
        
        for model_idx, model in enumerate(models):
            # 修复模型名称显示逻辑
            model_names = getattr(model, 'names', {})
            if model_names:
                # 显示第一个类别名称或者类别数量
                first_class = list(model_names.values())[0] if model_names else f"Model_{model_idx}"
                model_display = f"{first_class} (共{len(model_names)}个类别)"
            else:
                model_display = f"Model_{model_idx}"
            
            logging.info(f"[{taskId}] 🔍 使用模型 {model_idx+1} ({model_display}) 进行检测")

            original_shape = frame.shape[:2]  # (height, width)
            logging.debug(f"原始图像尺寸: {original_shape[1]}x{original_shape[0]}")

            # img = prepare_image(frame, imgsz, device)
            results = detect_objects(model, frame)
            
            # 获取详细的检测结果信息
            result = results[0]  # 获取第一个结果
            boxes = result.boxes if hasattr(result, 'boxes') else None
            
            # 记录帧处理统计信息
            frame_detections = []
            total_detections = len(boxes) if boxes is not None else 0
            high_conf_count = 0
            low_conf_count = 0
            
            # 记录图像处理信息
            # original_shape = frame.shape[:2]  # (height, width)
            # processed_shape = frame.shape[:2] if hasattr(frame, 'shape') else original_shape
            # logging.info(f"[{taskId}] 📊 帧 {frame_index} 处理信息 - 原始尺寸: {original_shape[1]}x{original_shape[0]}, 处理尺寸: {processed_shape[1]}x{processed_shape[0]}")
            # logging.info(f"[{taskId}] 📊 帧 {frame_index} 检测统计 - 总检测数: {total_detections}")
            
            # 添加诊断信息
            # if total_detections == 0:
            #     logging.warning(f"[{taskId}] ⚠️  帧 {frame_index} 无检测结果 - 可能原因分析:")
            #     logging.warning(f"[{taskId}]    • 模型类别设置: {list(model_names.values()) if model_names else '未知'}")
            #     logging.warning(f"[{taskId}]    • 置信度阈值: 0.5")
            #     logging.warning(f"[{taskId}]    • 图像亮度/对比度可能影响检测")
            #     logging.warning(f"[{taskId}]    • 目标可能超出模型训练范围")
            
            if boxes is not None:
                # 遍历检测结果
                for det_idx, det in enumerate(boxes):
                    xyxy = det.xyxy[0].cpu().numpy()  # 获取检测框坐标
                    conf = det.conf[0].cpu().item()  # 获取置信度
                    cls = det.cls[0].cpu().item()  # 获取类别编号
                    
                    # 记录所有检测结果（不仅仅是高置信度的）
                    class_name = model.names.get(int(cls), f'Class_{int(cls)}') if hasattr(model, 'names') else f'Class_{int(cls)}'
                    detection_info = {
                        'model': model_idx,
                        'class': class_name,
                        'confidence': conf,
                        'bbox': xyxy.tolist(),
                        'detected': conf > 0.01
                    }
                    frame_detections.append(detection_info)
                    
                    # 根据置信度分类统计
                    if conf > 0.01:
                        detected = True
                        high_conf_count += 1
                        label = f'{class_name} {conf:.2f}'
                        plot_one_box(xyxy, frame, label=label, color=colors(int(cls), True))
                        logging.info(f"[{taskId}] ✅ 高置信度检测 - 类别:{class_name}, 置信度:{conf:.3f}, 位置:[{int(xyxy[0])},{int(xyxy[1])},{int(xyxy[2])},{int(xyxy[3])}]")
                    else:
                        low_conf_count += 1
                        logging.debug(f"[{taskId}] ⚠️ 低置信度检测 - 类别:{class_name}, 置信度:{conf:.3f}, 位置:[{int(xyxy[0])},{int(xyxy[1])},{int(xyxy[2])},{int(xyxy[3])}]")
                
                # 显示详细的检测统计
                # logging.info(f"[{taskId}] 📈 模型{model_idx+1}详细统计:")
                logging.info(f"[{taskId}]• 高置信度检测 (>0.1): {high_conf_count} 个")
                logging.info(f"[{taskId}]• 低置信度检测 (≤0.1): {low_conf_count} 个")
                logging.info(f"[{taskId}]• 总检测数: {total_detections} 个")
                
                # 显示每个检测的详细信息
                if total_detections > 0:
                    logging.info(f"[{taskId}] 🎯 详细检测列表:")
                    for i, det_info in enumerate(frame_detections):
                        status = "🟢 高置信度" if det_info['detected'] else "🟡 低置信度"
                        bbox = det_info['bbox']
                        logging.info(f"[{taskId}]    [{i+1}] {status} | {det_info['class']} | 置信度: {det_info['confidence']:.3f} | 位置: [{int(bbox[0])},{int(bbox[1])},{int(bbox[2])},{int(bbox[3])}]")
            else:
                logging.info(f"[{taskId}] ❌ 本帧无检测结果")
            
            current_detections.extend(frame_detections)
        
        # 更新检测历史（保留最近10帧）
        detection_history.append({
            'frame': frame_index,
            'timestamp': time.time(),
            'detections': current_detections,
            'target_detected': detected
        })
        if len(detection_history) > 10:
            detection_history.pop(0)

        # 显示整体帧处理结果
        if detected:
            logging.info(f"[{taskId}] 🎉 帧 {frame_index} - 检测到目标! 开始录制流程...")
        else:
            logging.info(f"[{taskId}] 💤 帧 {frame_index} - 未检测到目标")
        
        # 如果检测到对象
        if detected:
            # 如果当前不在录制，则开始录制
            if not recording:
                recording = True
                frame_count = 0  # 重置帧计数
                buffer_frames = []  # 清空缓冲区
                first_detected_frame = frame.copy()
                print("开始录制视频流...")  # 保存第一帧
            buffer_frames.append(frame)
        else:
            # 如果当前在录制，且没有检测到对象
            if recording:
                buffer_frames.append(frame)
                frame_count += 1
                # 检查是否已处理60帧置信度低于阈值
                if frame_count >= 30:
                    recording = False
                    # 保存帧到磁盘
                    save_frames_to_disk(buffer_frames, temp_dir)
                    print("录制视频流已完成...")

                    # 使用 ffmpeg 编码视频
                    timestamp = int(time.time())
                    video_filename = f"output_{timestamp}_{taskId}.mp4"
                    output_file = os.path.join("output_videos", video_filename)
                    encode_video_with_ffmpeg(temp_dir, output_file)
                    print(f"已保存视频 {output_file}")

                    # 保存并上传第一帧图片
                    image_filename = f"frame_{timestamp}_{taskId}.jpg"
                    image_path = os.path.join("output_img", image_filename)
                    cv2.imwrite(image_path, first_detected_frame)
                    i_path = upload_to_minio(image_path, "img", image_filename, minio_client)
                    print(f"已保存并上传第一帧图片 {image_path} 到 MinIO")

                    # 上传视频到 MinIO
                    v_path = upload_to_minio(output_file, "video", video_filename, minio_client)
                    video_path = f"/{v_path}"
                    img_path = f"/{i_path}"
                    # 为传统录制模式生成alertId
                    alert_id = str(uuid.uuid4())
                    send_json_record(video_path, img_path, rtsp_url, timestamp, model_paths, taskId, 0, alert_id)

                    # 清空缓冲区，防止旧帧残留
                    buffer_frames = []
                    first_detected_frame = None
                    frame_count = 0  # 重置不活动计数器

                    # 删除临时文件
                    cleanup_temp_files(temp_dir)
    
    # 停止StreamProcessor并释放资源
    logging.info(f"[{taskId}] 正在停止StreamProcessor...")
    stream_processor.stop()
    logging.info(f"[{taskId}] StreamProcessor已停止")
    
    # 清理其他资源
    logging.info(f"[{taskId}] 正在释放其他资源...")
    cv2.destroyAllWindows()
    logging.info(f"[{taskId}] OpenCV窗口已关闭")
    logging.info(f"[{taskId}] 视频流处理任务完成 - 总处理帧数: {frame_index}")


def process_video_stream(name, rtsp_url, model_paths, stop_event, taskId):
    """
    处理视频流的主要函数，包含完整的日志记录
    
    Args:
        name: 处理任务名称
        rtsp_url: RTSP视频流地址
        model_paths: 模型路径列表
        stop_event: 停止事件
        taskId: 任务ID
    """
    logging.info(f"[{taskId}] 开始处理视频流任务: {name}")
    logging.info(f"[{taskId}] RTSP地址: {rtsp_url}")
    logging.info(f"[{taskId}] 使用模型数量: {len(model_paths)}")
    logging.info(f"[{taskId}] 模型路径: {model_paths}")

    # 加载模型
    logging.info(f"[{taskId}] 正在加载AI模型...")
    models, device, imgsz = load_models(model_paths)
    logging.info(f"[{taskId}] 模型加载完成，设备: {device}, 图像尺寸: {imgsz}")
    
    # 记录每个模型的信息
    for i, model in enumerate(models):
        logging.info(f"[{taskId}] 模型 {i+1}: {model.names if hasattr(model, 'names') else 'Unknown'}")

    # 使用 OpenCV 打开 RTSP 视频流
    logging.info(f"[{taskId}] 正在初始化RTSP视频流...")
    cap_objects, cap_properties = setup_rtsp_streams(rtsp_url)
    # 确保获取正确的cap对象（处理单个或多个流的情况）
    cap = cap_objects[0] if isinstance(cap_objects, list) else cap_objects
    
    if cap.isOpened():
        fps = cap.get(cv2.CAP_PROP_FPS)
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        logging.info(f"[{taskId}] 视频流初始化成功 - 分辨率: {width}x{height}, FPS: {fps:.2f}")
    else:
        logging.error(f"[{taskId}] 视频流初始化失败!")
        return

    # 初始化参数
    buffer_frames = []
    recording = False
    frame_count = 0
    first_detected_frame = None
    detection_history = []  # 记录检测历史
    
    logging.info(f"[{taskId}] 参数初始化完成")
    logging.info(f"[{taskId}] 开始处理视频流...")

    # 创建临时帧存储目录
    temp_dir = "temp_frames"
    if not os.path.exists(temp_dir):
        os.makedirs(temp_dir)
        logging.info(f"[{taskId}] 创建临时目录: {temp_dir}")

    max_retries = 5  # 最大重试次数
    retry_delay = 1  # 重试延迟时间（秒）
    frame_index = 0  # 帧索引计数器

    # 主循环，处理视频流直到停止事件触发
    while not stop_event.is_set():
        ret, frame = cap.read()
        
        # 增加帧索引计数
        frame_index += 1
        
        # 如果读取失败，尝试重新连接
        if not ret:
            logging.error("视频流读取失败，尝试重新初始化...")
            retry_count = 0
            while retry_count < max_retries and not stop_event.is_set():
                # 释放旧的 VideoCapture 对象
                if cap is not None:
                    cap.release()
                # 重新初始化 VideoCapture
                cap = cv2.VideoCapture(rtsp_url)
                if cap.isOpened():
                    logging.info("视频流重新初始化成功，继续处理。")
                    break
                else:
                    retry_count += 1
                    logging.warning(f"重试 {retry_count}/{max_retries} 次，等待 {retry_delay} 秒后重试...")
                    time.sleep(retry_delay)
            if retry_count >= max_retries:
                logging.error("视频流重新初始化失败，退出循环。")
                break
            continue

        # 对每个模型，准备图像并进行对象检测
        detected = False
        current_detections = []  # 当前帧的检测结果
        
        for model_idx, model in enumerate(models):
            # 修复模型名称显示逻辑
            model_names = getattr(model, 'names', {})
            if model_names:
                # 显示第一个类别名称或者类别数量
                first_class = list(model_names.values())[0] if model_names else f"Model_{model_idx}"
                model_display = f"{first_class} (共{len(model_names)}个类别)"
            else:
                model_display = f"Model_{model_idx}"
            
            logging.info(f"[{taskId}] 🔍 使用模型 {model_idx+1} ({model_display}) 进行检测")
            
            img = prepare_image(frame, imgsz, device)
            results = detect_objects(model, img)
            
            # 获取详细的检测结果信息
            result = results[0]  # 获取第一个结果
            boxes = result.boxes if hasattr(result, 'boxes') else None
            
            # 记录帧处理统计信息
            frame_detections = []
            total_detections = len(boxes) if boxes is not None else 0
            high_conf_count = 0
            low_conf_count = 0
            
            logging.info(f"[{taskId}] 📊 帧 {frame_index} 检测统计 - 总检测数: {total_detections}")
            
            # 添加诊断信息
            # if total_detections == 0:
            #     logging.warning(f"[{taskId}] ⚠️  帧 {frame_index} 无检测结果 - 可能原因分析:")
            #     logging.warning(f"[{taskId}]    • 模型类别设置: {list(model_names.values()) if model_names else '未知'}")
            #     logging.warning(f"[{taskId}]    • 置信度阈值: 0.5")
            #     logging.warning(f"[{taskId}]    • 图像亮度/对比度可能影响检测")
            #     logging.warning(f"[{taskId}]    • 目标可能超出模型训练范围")
            
            if boxes is not None:
                # 遍历检测结果
                for det_idx, det in enumerate(boxes):
                    xyxy = det.xyxy[0].cpu().numpy()  # 获取检测框坐标
                    conf = det.conf[0].cpu().item()  # 获取置信度
                    cls = det.cls[0].cpu().item()  # 获取类别编号
                    
                    # 记录所有检测结果（不仅仅是高置信度的）
                    class_name = model.names.get(int(cls), f'Class_{int(cls)}') if hasattr(model, 'names') else f'Class_{int(cls)}'
                    detection_info = {
                        'model': model_idx,
                        'class': class_name,
                        'confidence': conf,
                        'bbox': xyxy.tolist(),
                        'detected': conf > 0.01
                    }
                    frame_detections.append(detection_info)
                    
                    # 根据置信度分类统计
                    if conf > 0.01:
                        detected = True
                        high_conf_count += 1
                        label = f'{class_name} {conf:.2f}'
                        plot_one_box(xyxy, frame, label=label, color=colors(int(cls), True))
                        logging.info(f"[{taskId}] ✅ 高置信度检测 - 类别:{class_name}, 置信度:{conf:.3f}, 位置:[{int(xyxy[0])},{int(xyxy[1])},{int(xyxy[2])},{int(xyxy[3])}]")
                    else:
                        low_conf_count += 1
                        logging.debug(f"[{taskId}] ⚠️ 低置信度检测 - 类别:{class_name}, 置信度:{conf:.3f}, 位置:[{int(xyxy[0])},{int(xyxy[1])},{int(xyxy[2])},{int(xyxy[3])}]")
                
                # 显示详细的检测统计
                logging.info(f"[{taskId}] 📈 模型{model_idx+1}详细统计:")
                logging.info(f"[{taskId}]    • 高置信度检测 (>0.01): {high_conf_count} 个")
                logging.info(f"[{taskId}]    • 低置信度检测 (≤0.01): {low_conf_count} 个")
                logging.info(f"[{taskId}]    • 总检测数: {total_detections} 个")
                
                # 显示每个检测的详细信息
                if total_detections > 0:
                    logging.info(f"[{taskId}] 🎯 详细检测列表:")
                    for i, det_info in enumerate(frame_detections):
                        status = "🟢 高置信度" if det_info['detected'] else "🟡 低置信度"
                        bbox = det_info['bbox']
                        logging.info(f"[{taskId}]    [{i+1}] {status} | {det_info['class']} | 置信度: {det_info['confidence']:.3f} | 位置: [{int(bbox[0])},{int(bbox[1])},{int(bbox[2])},{int(bbox[3])}]")
            else:
                logging.info(f"[{taskId}] ❌ 本帧无检测结果")
            
            current_detections.extend(frame_detections)
        
        # 更新检测历史（保留最近10帧）
        detection_history.append({
            'frame': frame_index,
            'timestamp': time.time(),
            'detections': current_detections,
            'target_detected': detected
        })
        if len(detection_history) > 10:
            detection_history.pop(0)

        # 显示整体帧处理结果
        if detected:
            logging.info(f"[{taskId}] 🎉 帧 {frame_index} - 检测到目标! 开始录制流程...")
        else:
            logging.info(f"[{taskId}] 💤 帧 {frame_index} - 未检测到目标")
        
        # 如果检测到对象
        if detected:
            # 如果当前不在录制，则开始录制
            if not recording:
                recording = True
                frame_count = 0  # 重置帧计数
                buffer_frames = []  # 清空缓冲区
                first_detected_frame = frame.copy()
                print("开始录制视频流...")  # 保存第一帧
            buffer_frames.append(frame)
        else:
            # 如果当前在录制，且没有检测到对象
            if recording:
                buffer_frames.append(frame)
                frame_count += 1
                # 检查是否已处理60帧置信度低于阈值
                if frame_count >= 30:
                    recording = False
                    # 保存帧到磁盘
                    save_frames_to_disk(buffer_frames, temp_dir)
                    print("录制视频流已完成...")

                    # 使用 ffmpeg 编码视频
                    timestamp = int(time.time())
                    video_filename = f"output_{timestamp}_{taskId}.mp4"
                    output_file = os.path.join("output_videos", video_filename)
                    encode_video_with_ffmpeg(temp_dir, output_file)
                    print(f"已保存视频 {output_file}")

                    # 保存并上传第一帧图片
                    image_filename = f"frame_{timestamp}_{taskId}.jpg"
                    image_path = os.path.join("output_img", image_filename)
                    cv2.imwrite(image_path, first_detected_frame)
                    i_path = upload_to_minio(image_path, "img", image_filename, minio_client)
                    print(f"已保存并上传第一帧图片 {image_path} 到 MinIO")

                    # 上传视频到 MinIO
                    v_path = upload_to_minio(output_file, "video", video_filename, minio_client)
                    video_path = f"/{v_path}"
                    img_path = f"/{i_path}"
                    send_json_record(video_path, img_path, rtsp_url, timestamp, model_paths, taskId, 0)

                    # 清空缓冲区，防止旧帧残留
                    buffer_frames = []
                    first_detected_frame = None
                    frame_count = 0  # 重置不活动计数器

                    # 删除临时文件
                    cleanup_temp_files(temp_dir)
    # 释放资源
    logging.info(f"[{taskId}] 正在释放资源...")
    if cap is not None:
        cap.release()
        logging.info(f"[{taskId}] 视频捕获资源已释放")
    cv2.destroyAllWindows()
    logging.info(f"[{taskId}] OpenCV窗口已关闭")
    logging.info(f"[{taskId}] 视频流处理任务完成 - 总处理帧数: {frame_index}")


# 创建一个线程局部存储对象
thread_local = threading.local()

# 初始化 MAX_LEAVE
def initialize_thread_local():
    thread_local.MAX_LEAVE = 0
    thread_local.frame_count = 0  # 线程局部帧计数器

def process_video_frame_stream(name, rtsp_url, zlm_url, model_paths, stop_event, taskId, frame_boxs, frame_select, interval_time, frame_interval):
    # 初始化线程局部变量
    initialize_thread_local()

    models, device, imgsz = load_models(model_paths)
    cap = cv2.VideoCapture(rtsp_url)
    fps = cap.get(cv2.CAP_PROP_FPS)
    temp_dir, video_path, output_video_dir, output_img_dir = init_directories(taskId)

    # 状态变量
    recording = False
    no_target_frame_count = 0
    recording_frame_count = 0
    max_no_target_frames = interval_time
    record_uuid = None  # 唯一标识符
    imgid = 0
    stop_recording = False  # 初始化 stop_recording

    max_retries = 5  # 最大重试次数
    retry_delay = 1  # 重试延迟时间（秒）

    if frame_interval <= 0:
        frame_interval = 1

    print("开始处理视频流...")

    while not stop_event.is_set():  # 检查是否接收到停止事件
        ret, frame = cap.read()
        if not ret:
            logging.error("视频流读取失败，尝试重新初始化...")
            retry_count = 0
            while retry_count < max_retries and not stop_event.is_set():
                # 释放旧的 VideoCapture 对象
                if cap is not None:
                    cap.release()
                # 重新初始化 VideoCapture
                cap = cv2.VideoCapture(rtsp_url)
                if cap.isOpened():
                    logging.info("视频流重新初始化成功，继续处理。")
                    break
                else:
                    retry_count += 1
                    logging.warning(f"重试 {retry_count}/{max_retries} 次，等待 {retry_delay} 秒后重试...")
                    time.sleep(retry_delay)
            if retry_count >= max_retries:
                logging.error("视频流重新初始化失败，退出循环。")
                break
            continue  # 继续读取视频流

        # 每隔 frame_interval 帧进行一次检测
        thread_local.frame_count += 1
        if thread_local.frame_count % frame_interval == 0:
            # 分析当前帧
            if frame_select == 2:
                detected, frame_updated, stop_recording, recording = analyze_frame_target_entry(
                    taskId, frame, models, frame_boxs, imgsz, device, recording
                )
            elif frame_select == 3:
                detected, frame_updated, no_target_frame_count, stop_recording, recording, recording_frame_count = analyze_frame_target_absence(
                    frame, models, frame_boxs, imgsz, device,
                    no_target_frame_count, recording_frame_count, max_no_target_frames, recording
                )

        # 开始录制时处理
        if recording and record_uuid is None:
            recording = True
            record_uuid = str(uuid.uuid4())  # 生成唯一标识符
            print(f"开始录制，记录 UUID: {record_uuid}")

            # 保存第一帧图像并上传
            image_path, image_filename, timestamp = save_first_frame_image(frame_updated, taskId)
            img_path = upload_to_minio(image_path, "img", image_filename, minio_client)
            print(f"已保存并上传第一帧图片 {image_path} 到 MinIO")

            # 发送图片信息到 RabbitMQ
            send_json_box_record(
                video_path=None,  # 视频未完成时不上传 URL
                image_path=f"/{img_path}",
                rtsp_url=rtsp_url,
                timestamp=timestamp,
                model_paths=model_paths,
                task_id=taskId,
                alert_id=record_uuid  # 使用record_uuid作为alertId
            )
            print("已上传图片并发送信息到 RabbitMQ。")

        # 将当前帧保存为图片以便后续使用 FFmpeg 编码
        if recording:
            frame_filename = os.path.join(temp_dir, f"frame_{imgid:04d}.png")
            cv2.imwrite(frame_filename, frame_updated)  # 保存当前帧为图片
            imgid += 1

        if stop_recording:
            # 使用 FFmpeg 编码视频并保存
            output_file = os.path.join(output_video_dir, f"output_{record_uuid}.mp4")
            encode_video_with_ffmpeg(temp_dir, output_file)

            # 上传视频到 MinIO
            v_path = upload_to_minio(output_file, "video", f"output_{record_uuid}.mp4", minio_client)

            # 发送视频信息到 RabbitMQ
            send_json_box_record(
                video_path=f"/{v_path}",
                image_path=None,  # 图片已上传，无需重复发送
                rtsp_url=rtsp_url,
                timestamp=int(time.time()),
                model_paths=model_paths,
                task_id=taskId,
                alert_id=record_uuid  # 使用record_uuid作为alertId
            )
            print("已上传视频并发送信息到 RabbitMQ。")
            imgid = 0

            # 重置录制状态
            recording = False
            record_uuid = None
            recording_frame_count = 0  # 重置帧数
            stop_recording= False

            cleanup_temp_images(temp_dir)

            # 重置 MAX_LEAVE 计数器
            thread_local.MAX_LEAVE = 0

    cleanup_resources(cap, video_path)


def analyze_frame_target_entry(taskId, frame, models, frame_boxs, imgsz, device, recording):
    """
    分析单帧，目标闯入框时开始录制，目标离开框且未重新检测到时停止录制。
    """
    detected = False
    frame_updated = frame.copy()
    stop_recording = False

    # 获取线程局部的 MAX_LEAVE
    MAX_LEAVE = getattr(thread_local, 'MAX_LEAVE', 0)

    # 检测目标
    for model in models:
        img = prepare_image(frame, imgsz, device)
        results = detect_objects(model, img)

        # 遍历每个检测到的目标
        for det in results[0].boxes:
            xyxy = det.xyxy[0].cpu().numpy()
            conf = det.conf[0].cpu().item()
            cls = det.cls[0].cpu().item()

            # 如果置信度大于0.3，检查目标是否在框内
            if conf > 0.01:
                target_in_box = any(is_within_box(xyxy, box) for box in frame_boxs)

                if target_in_box:  # 目标在框内
                    detected = True
                    label = f'{model.names[int(cls)]} {conf:.2f}'
                    plot_one_box(xyxy, frame_updated, label, color=colors(int(cls), True))

    # 如果没有目标在框内，进行停止录制的判断
    if not detected and recording:
        MAX_LEAVE += 1
        thread_local.MAX_LEAVE = MAX_LEAVE  # 更新线程局部的 MAX_LEAVE

    # 绘制框
    for box in frame_boxs:  # 绘制所有用户指定的框
        plot_frame_box(box, frame_updated, color=(0, 0, 255), label="")  # 使用红色

    # 逻辑处理：目标进入框内立即开始录制，目标离开框内超过max_no_target_frames帧停止录制
    if detected and not recording:
        recording = True
        thread_local.MAX_LEAVE = 0  # 重置未检测计数器
        print("目标进入框内，开始录制...")
    elif not detected and recording:  # 未检测到目标且当前正在录制
        if MAX_LEAVE >= 30:  # 目标离开框内超过max_no_target_frames帧停止录制
            stop_recording = True
            recording = False
            print("目标已离开，停止录制视频。")


    return detected, frame_updated, stop_recording, recording

def encode_video_with_ffmpeg(temp_dir, output_file):
    """
    使用 FFmpeg 编码视频并保存到输出目录。
    """
    ffmpeg_command = [
        'ffmpeg', '-y', '-i', os.path.join(temp_dir, 'frame_%04d.png'),
        '-c:v', 'libx264', '-pix_fmt', 'yuv420p', output_file
    ]
    subprocess.run(ffmpeg_command, check=True)

def cleanup_temp_images(temp_dir):
    """
    清理临时的图片文件。
    """
    for file in os.listdir(temp_dir):
        if file.endswith(".png"):
            file_path = os.path.join(temp_dir, file)
            os.remove(file_path)
    print(f"已清理临时图片文件：{temp_dir}")




def analyze_frame_target_absence(frame, models, frame_boxs, imgsz, device,
                                  no_target_frame_count, recording_frame_count,
                                  max_no_target_frames, recording, max_recording_frames=60):
    """
    分析单帧，人员脱岗时开始录制，录制固定帧数后停止。
    """
    detected = False
    frame_updated = frame.copy()
    stop_recording = False

    # 检测目标
    for model in models:
        img = prepare_image(frame, imgsz, device)
        results = detect_objects(model, img)

        for det in results[0].boxes:
            xyxy = det.xyxy[0].cpu().numpy()
            conf = det.conf[0].cpu().item()
            cls = det.cls[0].cpu().item()

            if conf > 0.01:  # 置信度筛选
                if any(is_within_box(xyxy, box) for box in frame_boxs):  # 目标在框内
                    detected = True
                    # 绘制目标框
                    label = f'{model.names[int(cls)]} {conf:.2f}'
                    plot_one_box(xyxy, frame_updated, label=label, color=colors(int(cls), True))

    # 绘制所有用户指定的框
    for box in frame_boxs:  # 绘制所有用户指定的框
        plot_frame_box(box, frame_updated, color=(0, 0, 255), label="")  # 使用红色绘制框

    # 逻辑处理：目标未检测到时开始录制，持续一定帧数后停止
    if not detected:
        no_target_frame_count += 1
        if no_target_frame_count >= max_no_target_frames and not recording:
            recording = True
            recording_frame_count = 0
            no_target_frame_count = 0
            print("未检测到目标，开始录制...")
    else:
        no_target_frame_count = 0  # 目标检测到，重置未检测计数

    # 如果正在录制，则累加录制帧数
    if recording:
        recording_frame_count += 1
        if recording_frame_count >= max_recording_frames:
            stop_recording = True
            recording = False
            recording_frame_count = 0
            no_target_frame_count = 0  # 重置未检测计数器
            print(f"录制达到 {max_recording_frames} 帧，停止录制。")

    return detected, frame_updated, no_target_frame_count, stop_recording, recording, recording_frame_count


def save_video(frame, output_video_dir,fps,taskId):
    """
    使用 FFmpeg 编码视频并保存到输出目录，直接将每一帧写入视频文件。
    """
    timestamp = int(time.time())
    video_filename = f"output_{timestamp}_{taskId}.mp4"

    unique_id = str(uuid.uuid4())
    video_path = os.path.join(output_video_dir, f"video_{taskId}_{unique_id}")
    os.makedirs(video_path, exist_ok=True)

    # 初始化 VideoWriter 用于实时写入视频
    output_file = os.path.join(video_path, video_filename)
    fourcc = cv2.VideoWriter_fourcc(*'mp4v')  # 使用 mp4 编码
    video_writer = cv2.VideoWriter(output_file, fourcc, fps, (frame.shape[1], frame.shape[0]))

    # 将当前帧写入视频文件
    video_writer.write(frame)

    # 释放 VideoWriter 资源
    video_writer.release()

    # 返回文件路径和视频文件名
    return output_file, video_filename, timestamp

def save_first_frame_image(frame,taskId):
    # 保存图像到本地文件
    timestamp = int(time.time())
    image_filename = f"frame_{timestamp}_{taskId}.jpg"
    image_path = os.path.join("output_img", image_filename)
    cv2.imwrite(image_path, frame)

    return image_path, image_filename, timestamp

def init_directories(taskId):
    """
    初始化所需目录。
    """
    unique_id = str(uuid.uuid4())
    temp_dir = f"temp/temp_frames_{taskId}"
    video_path = os.path.join(temp_dir, taskId + "_" + unique_id)
    output_video_dir = os.path.join(video_path, "output_videos")
    output_img_dir = os.path.join(video_path, "output_img")

    os.makedirs(temp_dir, exist_ok=True)
    os.makedirs(output_video_dir, exist_ok=True)
    os.makedirs(output_img_dir, exist_ok=True)

    return temp_dir,video_path, output_video_dir, output_img_dir

def is_within_box(target_xyxy, box_xyxy):
    """
    判断目标框的宽或高有一半进入指定框时返回True
    """
    target_left, target_top, target_right, target_bottom = target_xyxy
    box_left, box_top, box_right, box_bottom = box_xyxy

    # 目标框的宽度和高度
    target_width = target_right - target_left
    target_height = target_bottom - target_top

    # 目标框的一半宽度和高度
    target_half_width = target_width / 2
    target_half_height = target_height / 2

    # 判断目标框的至少一半宽度或高度是否进入指定框
    if (target_left < box_right and target_right > box_left and
        target_top < box_bottom and target_bottom > box_top):
        # 检查至少一半宽度进入
        if (target_left < box_right and target_right > box_left and
            target_right - box_left >= target_half_width and
            box_right - target_left >= target_half_width):
            return True

        # 检查至少一半高度进入
        if (target_top < box_bottom and target_bottom > box_top and
            target_bottom - box_top >= target_half_height and
            box_bottom - target_top >= target_half_height):
            return True

    return False

def cleanup_resources(cap, video_path):
    """
    清理资源，包括释放视频流和删除临时文件。
    """
    cap.release()
    cv2.destroyAllWindows()
    if os.path.exists(video_path):
        shutil.rmtree(video_path)
