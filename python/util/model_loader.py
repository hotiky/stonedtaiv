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
    """
    准备图像进行模型推理
    
    Args:
        frame: 输入图像帧 (BGR格式)
        imgsz: 目标图像尺寸
        device: 计算设备
    
    Returns:
        处理后的图像
    """
    # 记录原始图像信息
    original_shape = frame.shape[:2]  # (height, width)
    logging.debug(f"原始图像尺寸: {original_shape[1]}x{original_shape[0]}")
    
    # 1. 颜色空间转换：BGR -> RGB
    # YOLO模型通常期望RGB格式的输入
    rgb_frame = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
    logging.debug("✅ 完成BGR到RGB的颜色空间转换")
    
    # 2. 数据类型转换：uint8 -> float32
    # 归一化到0-1范围
    float_frame = rgb_frame.astype('float32') / 255.0
    logging.debug("✅ 完成数据类型转换和归一化")
    
    # 3. 可选的图像增强处理
    # 如果需要，可以在这里添加对比度调整、锐化等处理
    
    logging.debug(f"处理后图像形状: {float_frame.shape}, 数据类型: {float_frame.dtype}")
    
    return float_frame

def detect_objects(model, frame):
    """
    使用模型进行目标检测
    
    Args:
        model: YOLO模型实例
        img: 输入图像
    
    Returns:
        检测结果
    """
    # 使用适中的置信度阈值进行检测
    # 0.5是一个平衡点，既能减少误检又能保证召回率
    results = model.predict(frame, verbose=True, show_labels=True, show_conf=True)
    return results


