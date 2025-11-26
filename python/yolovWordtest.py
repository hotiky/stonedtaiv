from ultralytics import YOLO

# 加载模型
model = YOLO("yolov8s-world.pt")

model.set_classes(["people"])

# 预测一张图片
results = model.predict(
    source="text/textimg/1.jpg",
    save=True,  # 是否在推理结束后保存结果
    show=False,  # 是否在推理结束后显示结果
    project='runs/yolovword/protectiondevice',
    conf=0.5
)