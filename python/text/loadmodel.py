import torch
import os


def load_pytorch_model(model_path, model_class=None, device=None):
    """
    加载PyTorch模型文件(.pt)

    Args:
        model_path (str): 模型文件路径
        model_class (class, optional): 模型类定义，如果.pt文件只包含权重则需要提供
        device (torch.device, optional): 指定加载设备

    Returns:
        torch.nn.Module: 初始化完成的模型

    Raises:
        FileNotFoundError: 模型文件不存在
        ValueError: 参数不正确
    """
    # 检查文件是否存在
    if not os.path.exists(model_path):
        raise FileNotFoundError(f"模型文件不存在: {model_path}")

    # 如果未指定设备，自动选择
    if device is None:
        device = torch.device('cuda' if torch.cuda.is_available() else 'cpu')

    try:
        # 尝试直接加载模型
        model = torch.load(model_path, map_location=device)

        # 如果加载的是模型权重字典，则需要模型类
        if isinstance(model, dict) and 'state_dict' in model:
            if model_class is None:
                raise ValueError("检测到保存的是检查点文件，需要提供model_class参数")
            model_instance = model_class()
            model_instance.load_state_dict(model['state_dict'])
            model = model_instance
        elif isinstance(model, dict):
            if model_class is None:
                raise ValueError("检测到保存的是状态字典，需要提供model_class参数")
            model_instance = model_class()
            model_instance.load_state_dict(model)
            model = model_instance

    except Exception as e:
        # 如果直接加载失败，尝试作为状态字典加载
        if model_class is None:
            raise ValueError("加载模型失败，需要提供model_class参数") from e


        model_instance = model_class()
        state_dict = torch.load(model_path, map_location=device)
        model_instance.load_state_dict(state_dict)
        model = model_instance

    # 设置为评估模式
    model.eval()

    return model

# 使用示例
# 1. 加载完整模型
# model = load_pytorch_model('model.pt')

# 2. 加载权重文件（需要提供模型类）
# model = load_pytorch_model('weights.pt', model_class=YourModelClass)

# 3. 指定设备加载
device = torch.device('cpu')
model = load_pytorch_model(r'D:\PycharmProjects\ai_video_users\ai_video_free\yolov8s-world.pt', device=device)
