import os
import platform
import shutil
import subprocess
import time
import uuid
import threading
import logging

import cv2

from ultralytics.utils.plotting import colors, Annotator
from util.myutils import create_output_dirs, setup_rtsp_streams, send_json_record,send_json_box_record
from util.model_loader import load_models, prepare_image, detect_objects
from util.createbox import plot_one_box,plot_frame_box
from util.uploader import initialize_minio_client, setup_minio_bucket, upload_to_minio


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

def process_video_stream(name, rtsp_urls, model_paths, stop_event, taskId):

    # 加载模型
    models, device, imgsz = load_models(model_paths)

    # 使用 OpenCV 打开 RTSP 视频流
    cap_objects, cap_properties = setup_rtsp_streams(rtsp_urls)

    # 初始化参数
    buffer_frames = [[] for _ in range(len(rtsp_urls))]
    recording = [False] * len(rtsp_urls)
    frame_count = [0] * len(rtsp_urls)
    first_detected_frames = [None] * len(rtsp_urls)
    print("开始处理视频流...")

    # 创建临时帧存储目录
    temp_dir = "temp_frames"
    if not os.path.exists(temp_dir):
        os.makedirs(temp_dir)

    # 主循环，处理视频流直到停止事件触发
    while not stop_event.is_set():
        frames = []
        # 从每个视频流中读取一帧
        for cap in cap_objects:
            ret, frame = cap.read()
            if not ret:
                break
            frames.append(frame)

        # 如果没有读取到任何帧，退出循环
        if len(frames) == 0:
            break

        # 处理每一帧
        for i, frame in enumerate(frames):
            # 对每个模型，准备图像并进行对象检测
            for model in models:
                img = prepare_image(frame, imgsz, device)
                results = detect_objects(model, img)
                detected = False
                # 遍历检测结果
                for det in results[0].boxes:
                    xyxy = det.xyxy[0].cpu().numpy()  # 获取检测框坐标
                    conf = det.conf[0].cpu().item()  # 获取置信度
                    cls = det.cls[0].cpu().item()  # 获取类别编号
                    if conf > 0.7:  # 置信度大于0.7时处理
                        detected = True
                        label = f'{model.names[int(cls)]} {conf:.2f}'
                        plot_one_box(xyxy, frame, label=label, color=colors(int(cls), True))

                # 如果检测到对象
                if detected:
                    # 如果当前不在录制，则开始录制
                    if not recording[i]:
                        recording[i] = True
                        frame_count[i] = 0  # 重置帧计数
                        buffer_frames[i] = []  # 清空缓冲区
                        first_detected_frames[i] = frame.copy()
                        print(f"开始录制视频流 {i}...")  # 保存第一帧
                    buffer_frames[i].append(frame)
                else:
                    # 如果当前在录制，且没有检测到对象
                    if recording[i]:
                        buffer_frames[i].append(frame)
                        frame_count[i] += 1
                        # 检查是否已处理30帧置信度低于阈值
                        if frame_count[i] >= 60:
                            recording[i] = False
                            # 保存帧到磁盘
                            save_frames_to_disk(buffer_frames[i], temp_dir)
                            print(f"录制视频流 {i} 已完成...")

                            # 使用 ffmpeg 编码视频
                            timestamp = int(time.time())
                            video_filename = f"output_{timestamp}_{taskId}_{i}.mp4"
                            output_file = os.path.join("output_videos", video_filename)
                            encode_video_with_ffmpeg(temp_dir, output_file)
                            print(f"已保存视频 {output_file}")

                            # 保存并上传第一帧图片
                            image_filename = f"frame_{timestamp}_{taskId}_{i}.jpg"
                            image_path = os.path.join("output_img", image_filename)
                            cv2.imwrite(image_path, first_detected_frames[i])
                            i_path = upload_to_minio(image_path, "img", image_filename, minio_client)
                            print(f"已保存并上传第一帧图片 {image_path} 到 MinIO")

                            # 上传视频到 MinIO
                            v_path = upload_to_minio(output_file, "video", video_filename, minio_client)
                            video_path = f"/{v_path}"
                            img_path = f"/{i_path}"
                            send_json_record(video_path, img_path, rtsp_urls[i], timestamp, model_paths, taskId, i)

                            # 清空缓冲区，防止旧帧残留
                            buffer_frames[i] = []
                            first_detected_frames[i] = None
                            frame_count[i] = 0  # 重置不活动计数器

                            # 删除临时文件
                            cleanup_temp_files(temp_dir)
    # 释放资源
    for cap in cap_objects:
        cap.release()
    cv2.destroyAllWindows()


# 创建一个线程局部存储对象
thread_local = threading.local()

# 初始化 MAX_LEAVE
def initialize_thread_local():
    thread_local.MAX_LEAVE = 0
    thread_local.frame_count = 0  # 线程局部帧计数器

def process_video_frame_stream(name, rtsp_urls, zlm_url, model_paths, stop_event, taskId, frame_boxs, frame_select, interval_time, frame_interval):




    # 初始化线程局部变量
    initialize_thread_local()

    models, device, imgsz = load_models(model_paths)
    rtsp_url = rtsp_urls[0]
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
                cap = cv2.VideoCapture(rtsp_urls)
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
                unique_id=record_uuid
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
                unique_id=record_uuid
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

            # 如果置信度大于0.7，检查目标是否在框内
            if conf > 0.7:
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

            if conf > 0.7:  # 置信度筛选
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
