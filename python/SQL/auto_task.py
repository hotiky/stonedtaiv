from HTTP_api.thread_manager import get_thread_status, start_thread, start_frame_thread
from SQL.mysqlCinfig import select_tasks, select_camera, select_models, update_task
import logging

from ZLM.zlmConfig import extract_parts_from_url


def autoTask():
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
    logging.info("自动任务开始")
    tasks = select_tasks()
    for task in tasks:
        # 修改为使用键名访问
        logging.info(f"检测到任务 {task['task_name']},正在启动")
        taskstatus = (get_thread_status(task['task_tagging']))
        if taskstatus.get("status") == "notfound":
            camera = select_camera(task['camera_id'])

            # 修改为使用键名访问camera字段
            width = camera[0]['camera_width']
            height = camera[0]['camera_height']
            camerafps = camera[0]['video_rate']

            fps = 0

            if task['frame_interval'] is not None:
                fps = camerafps * task['frame_interval']
            box = transform_coordinates(task['frame_boxs'], width, height)

            url = []
            url.append(camera[0]['video_streaming'])

            models = select_models(task['ids'])

            model_paths = []
            for model in models:
                model_paths.append(model['model'])

            type = task['frame_select']
            if type == 1:
                name = start_thread(url, model_paths, task['task_name'])
                if name is None:
                    logging.info(f"启动失败，线程名为{name}")
                if update_task(task['id'], name):
                    logging.info(f"启动成功，线程名为{name}")

            if type > 1:
                name = start_frame_thread(url, camera[0]['zlm_url'], model_paths, task['task_name'], box, type, fps, task['target_number'])
                if name is None:
                    logging.info(f"启动失败，线程名为{name}")
                if update_task(task['id'], name):
                    logging.info(f"启动成功，线程名为{name}")



def transform_coordinates(data_str, width, height):
    # 去掉字符串的外部括号并分割成矩形框的字符串数组
    data_str = data_str.replace("[[", "").replace("]]", "")
    rectangles = data_str.split("],[")

    # 用于存储结果
    transformed_rectangles = []

    # 遍历每个矩形框
    for rect in rectangles:
        # 分割矩形框的坐标并去掉多余的引号
        values = rect.split(",")
        x1 = float(values[0].replace("\"", "")) * width
        y1 = float(values[1].replace("\"", "")) * height
        x2 = float(values[2].replace("\"", "")) * width
        y2 = float(values[3].replace("\"", "")) * height

        # 将坐标转换为列表并添加到结果列表
        transformed_rectangles.append([round(x1, 1), round(y1, 1), round(x2, 1), round(y2, 1)])

    # 返回嵌套列表
    return transformed_rectangles
