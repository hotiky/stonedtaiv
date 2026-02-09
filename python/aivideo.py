from flask import Flask
from HTTP_api.routes import setup_routes
import torch.multiprocessing as mp
from multiprocessing import Process
from SQL.auto_task import autoTask

# 将多进程相关代码放到 main 块中
app = Flask(__name__)
setup_routes(app)


if __name__ == '__main__':
    # 设置多进程启动方法为 spawn，以避免 Windows 平台下的挂起问题
    mp.set_start_method('spawn', force=True)
    # task_process = Process(target=autoTask)
    # task_process.start()
    # 启动 Flask 服务`
    app.run(host='0.0.0.0', port=5050)


