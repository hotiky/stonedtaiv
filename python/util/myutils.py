import logging
import os
import re
import cv2
import time


from rabbitmq.rabbitmq_utils import send_to_rabbitmq, send_to_the_rabbitmq
logging.basicConfig(level=logging.INFO,format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

def split_string(model_paths):
    if not isinstance(model_paths, (list, tuple)):
        model_paths = [model_paths]
    return [os.path.basename(path) for path in model_paths]

def create_output_dirs():
    output_dirs = ["output_videos", "output_json", "output_img"]
    for output_dir in output_dirs:
        os.makedirs(output_dir, exist_ok=True)

def create_video_writer(frame_width, frame_height, index, fourcc, fps, first_frame):
    video_filename = f'output_{index}_{int(time.time())}.mp4'
    video_file = os.path.join("output_videos", video_filename)
    video_writer = cv2.VideoWriter(video_file, fourcc, fps, (frame_width, frame_height))

    image_filename = f'first_frame_{index}_{int(time.time())}.jpg'
    image_file = os.path.join("output_img", image_filename)
    cv2.imwrite(image_file, first_frame)

    return video_writer, video_filename, image_filename

def setup_rtsp_streams(rtsp_url):
    logging.info(f"📡 正在初始化RTSP视频流: {rtsp_url}")
    cap_object = cv2.VideoCapture(rtsp_url)
    cap_properties = []
    
    # 直接处理单个VideoCapture对象，而不是尝试迭代
    if not cap_object.isOpened():
        error_msg = "❌ 无法打开RTSP流"
        logging.error(error_msg)
        raise IOError(error_msg)
    
    # 获取流属性
    frame_width = int(cap_object.get(cv2.CAP_PROP_FRAME_WIDTH))
    frame_height = int(cap_object.get(cv2.CAP_PROP_FRAME_HEIGHT))
    fps = cap_object.get(cv2.CAP_PROP_FPS)
    buffer_size = cap_object.get(cv2.CAP_PROP_BUFFERSIZE)
    
    cap_properties.append((frame_width, frame_height))
    
    logging.info("📹 视频流属性:")
    logging.info(f"   • 分辨率: {frame_width}x{frame_height}")
    logging.info(f"   • 帧率: {fps:.2f} FPS")
    logging.info(f"   • 缓冲区大小: {buffer_size}")
    logging.info(f"   • 流状态: 已成功打开 ✅")
    
    return cap_object, cap_properties

def show_frame(frame, display_width, display_height, i):
    resized_frame = cv2.resize(frame, (display_width, display_height))
    cv2.imshow(f"RTSP Stream {i}", resized_frame)
    cv2.resizeWindow(f"RTSP Stream {i}", display_width, display_height)

def send_json_record(video_filename, image_filename, video_stream, timestamp, model_paths, taskId, index, alert_id=None):
    record = {
        "videoPath": video_filename,
        "imgPath": image_filename,
        # "rtspUrl": video_stream,
        "timestamp": time.strftime('%Y-%m-%d %H:%M:%S', time.localtime(timestamp)),
        # "model": split_string(model_paths),
        "taskId": taskId,
        # "index": index,
        "alertId": alert_id
    }
    send_to_the_rabbitmq('json_queuevideo', record)

def send_json_box_record(video_path, image_path, rtsp_url, timestamp, model_paths, task_id, alert_id):
    """
    发送记录数据。

    Args:
        video_path (str | None): 视频文件路径。
        image_path (str | None): 图片文件路径。
        rtsp_url (str): 视频流 URL。
        timestamp (int): 时间戳。
        model_paths (list): 模型路径列表。
        task_id (str): 任务 ID。
        alert_id (str): 告警唯一标识符，用于关联同一次告警的图片和视频。
    """
    data = {
        "taskId": task_id,
        "timestamp": time.strftime('%Y-%m-%d %H:%M:%S', time.localtime(timestamp)),
        "rtspUrl": rtsp_url,
        "model": split_string(model_paths),
        "alertId": alert_id,  # 使用alertId替代原来的uniqueId
    }

    if video_path:
        data["videoPath"] = video_path
    if image_path:
        data["imgPath"] = image_path

    send_to_the_rabbitmq('json_queuevideo', data)


def extract_and_split_times(progress_string):
    pattern = r'(\d\d:\d\d)'

    times = re.findall(pattern, progress_string)

    if len(times) >= 2:
        elapsed_time = times[0]
        remaining_time = times[1]
        return elapsed_time, remaining_time
    else:
        return None, None

def extract_and_split_epoch(progress_string):
    pattern = r'Epoch:\s*(\d+)/(\d+)'

    match = re.search(pattern, progress_string)

    if match:
        current_epoch = int(match.group(1))
        total_epochs = int(match.group(2))
        return current_epoch, total_epochs
    else:
        return None, None

def parse_time(time_str):
    """将MM:SS格式的时间字符串转换为秒数"""
    minutes, seconds = map(int, time_str.split(':'))
    return minutes * 60 + seconds











