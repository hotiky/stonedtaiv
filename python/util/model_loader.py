import logging

import cv2
import torch

from ultralytics import YOLO
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

def load_models(labels):
    """
    加载YOLO World模型并设置检测类别
    
    Args:
        labels: 要检测的类别标签列表
    
    Returns:
        tuple: (models列表, 设备, 图像尺寸)
    """
    logging.info(f"🎯 加载模型标签为：{labels}")
    models = []
    device = 'cuda' if torch.cuda.is_available() else 'cpu'
    imgsz = 640
    
    # 加载YOLO World模型
    logging.info("🚀 正在加载YOLOv8s-world模型...")
    model = YOLO("yolov8s-world.pt")
    
    # 对于YOLO World，需要特殊处理
    if labels and len(labels) > 0:
        logging.info(f"🔧 设置YOLO World检测类别: {labels}")
        # YOLO World使用set_classes方法
        model.set_classes(labels)
        model_names = getattr(model, 'names', {})
        logging.info(f"📋 模型类别映射: {model_names}")
        
        # 显示详细的类别信息
        if model_names:
            logging.info("📊 详细类别映射:")
            for class_id, class_name in model_names.items():
                logging.info(f"   ID {class_id}: {class_name}")
    else:
        logging.warning("⚠️ 未提供检测标签，使用模型默认类别")
        model_names = getattr(model, 'names', {})
        if model_names:
            logging.info("📋 默认类别映射:")
            for class_id, class_name in model_names.items():
                logging.info(f"   ID {class_id}: {class_name}")
    
    models.append(model)
    logging.info("✅ 模型加载完成")
    
    # 显示设备和配置信息
    logging.info(f"🖥️  运行设备: {device}")
    logging.info(f"📐 图像尺寸: {imgsz}x{imgsz}")
    logging.info(f"⚡ 检测置信度阈值: 0.7")
    
    return models, device, imgsz

def load_truck_models(model_path):
    # 检查 CUDA 是否可用
    device = 'cuda' if torch.cuda.is_available() else 'cpu'
    # 加载 YOLO 模型
    model = YOLO(model_path)
    # 将模型移动到相应的设备
    model.to(device)

    return model


def prepare_image(frame, imgsz, device):
    return frame

def detect_objects(model, img):
    """
    使用模型进行目标检测
    
    Args:
        model: YOLO模型实例
        img: 输入图像
    
    Returns:
        检测结果
    """
    # 对于调试目的，使用更低的置信度阈值
    # 在生产环境中建议使用更高的阈值(如0.5-0.7)
    results = model.predict(img, verbose=True, conf=0.3, show_labels=True, show_conf=True)
    return results


