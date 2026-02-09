import json
import os
import re
import logging
import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry

from util.yamlConfig import read_config

# from config.config import ZLM_HOST, ZLM_PORT, ZLM_SECRET


# 日志初始化
logger = logging.getLogger("zlm_api")
logger.setLevel(logging.INFO)
handler = logging.StreamHandler()
formatter = logging.Formatter("%(asctime)s [ZLM] %(levelname)s: %(message)s")
handler.setFormatter(formatter)
logger.addHandler(handler)


config = read_config()
sql_config = config['zlm']

ZLM_HOST = os.getenv('ZLM_HOST', sql_config['host'])
ZLM_PORT = os.getenv('ZLM_PORT', sql_config['port'])
ZLM_SECRET = os.getenv('ZLM_SECRET', sql_config['secret'])

ZLM_BASE_URL = f"http://{ZLM_HOST}:{ZLM_PORT}"

# 配置验证
if not all([ZLM_HOST, ZLM_PORT, ZLM_SECRET]):
    logger.critical("ZLM配置参数不完整！请检查环境变量或配置文件");
def get_video_status(zlmurl):
    """检查媒体流是否在线"""
    if not (app_stream := extract_parts_from_url(zlmurl)):
        logger.error(f"URL格式错误: {zlmurl}")
        return False


    zlm_app, zlm_stream = app_stream
    url = f"{ZLM_BASE_URL}/index/api/isMediaOnline"

    payload = {
        "secret": ZLM_SECRET,
        "schema": "ts",
        "vhost": f"{ZLM_HOST}:{ZLM_PORT}",
        "app": zlm_app,
        "stream": zlm_stream
    }

    session = _create_session()
    try:
        response = session.post(url, json=payload)
        response.raise_for_status()
        data = response.json()

        if data.get("code") != 0:
            logger.error(f"ZLM状态检查失败: {data.get('msg')}")
            return False

        return data.get("online", False)

    except requests.RequestException as e:
        logger.error(f"网络请求失败: {str(e)}")
    except json.JSONDecodeError:
        logger.error("ZLM返回无效JSON响应")
    except KeyError:
        logger.error("响应缺少online字段")
    finally:
        session.close()

    return False



def start_video(zlmurl, videourl):
    """创建视频流代理"""
    if not (app_stream := extract_parts_from_url(zlmurl)):
        logger.error(f"URL格式错误: {zlmurl}")
        return False, None

    zlm_app, zlm_stream = app_stream
    url = f"{ZLM_BASE_URL}/index/api/addStreamProxy"

    payload = {
        "secret": ZLM_SECRET,
        "vhost": f"{ZLM_HOST}:{ZLM_PORT}",
        "app": zlm_app,
        "url": videourl,
        "stream": zlm_stream
    }
    payload = set_fixed_config(payload)

    session = _create_session()
    try:
        response = session.post(url, json=payload)
        response.raise_for_status()
        data = response.json()

        if data.get("code") != 0:
            msg = data.get("msg", "Unknown error")
            logger.error(f"创建代理失败: {msg}")
            return False, msg

        video_url = f"{ZLM_BASE_URL}/{zlm_app}/{zlm_stream}.live.ts"
        logger.info(f"视频代理创建成功: {video_url}")
        return True, video_url

    except requests.RequestException as e:
        logger.error(f"网络请求失败: {str(e)}")
        return False, "network_error"
    finally:
        session.close()


def stop_video(videourl):
    """
    停止并删除指定的视频流代理

    :param videourl: 视频流地址，格式应为 http://host:port/app/stream
    :return: 成功True，失败False
    """
    # 从URL提取应用名和流名
    if not (app_stream := extract_parts_from_url(videourl)):
        logger.error(f"关闭流失败：URL格式无效 - {videourl}")
        return False

    zlm_app, zlm_stream = app_stream
    url = f"{ZLM_BASE_URL}/index/api/close_streams"

    payload = {
        "secret": ZLM_SECRET,
        "vhost": f"{ZLM_HOST}:{ZLM_PORT}",
        "app": zlm_app,
        "stream": zlm_stream,
        "force": True  # 强制关闭流
    }

    session = _create_session()
    try:
        logger.info(f"尝试关闭流：应用={zlm_app}, 流={zlm_stream}")
        response = session.post(url, json=payload)
        response.raise_for_status()

        # 检查ZLM响应
        data = response.json()
        if data.get("code") != 0:
            msg = data.get("msg", "未知错误")
            logger.error(f"关闭流失败：{msg}")
            return False

        # 检查实际关闭结果
        closed_count = data.get("count", 0)
        if closed_count > 0:
            logger.info(f"成功关闭{closed_count}个流实例")
            return True

        logger.warning("没有找到要关闭的流实例")
        return False

    except requests.RequestException as e:
        logger.error(f"关闭流网络请求失败: {str(e)}")
    except json.JSONDecodeError:
        logger.error("ZLM返回无效JSON响应")
    finally:
        session.close()

    return False


def _create_session():
    """创建带重试机制的会话"""
    session = requests.Session()
    retry = Retry(
        total=3,
        backoff_factor=0.5,
        status_forcelist=[500, 502, 503, 504]
    )
    adapter = HTTPAdapter(max_retries=retry)
    session.mount("http://", adapter)
    session.mount("https://", adapter)
    return session


def extract_parts_from_url(url):
    # 检查参数类型，如果不是字符串或字节类型则返回None
    if not isinstance(url, (str, bytes)):
        logger.error(f"URL参数类型错误: 期望字符串或字节类型，实际得到 {type(url)}")
        return None
        
    # 支持相对路径格式的URL，如 /app/stream
    if url.startswith('/'):
        pattern = r"^/(?P<app>[^/]+)/(?P<stream>[^/?#.]+)"
    else:
        # 完整URL格式，如 http://host:port/app/stream
        pattern = r"^(?:https?://)?[^/]+/(?P<app>[^/]+)/(?P<stream>[^/?#.]+)"
    
    if match := re.search(pattern, url.strip()):
        return match.group("app"), match.group("stream")
    return None


def set_fixed_config(config):
    """设置固定配置项"""
    fixed = {
        "retry_count": -1,
        "rtp_type": 0,
        "timeout_sec": 5,
        "mp4_max_second": 10,
        "enable_ts": True,
        "auto_close": False,
        "enable_hls": False,
        "enable_hls_fmp4": False,
        "enable_mp4": False,
        "enable_rtsp": False,
        "enable_rtmp": False,
        "enable_fmp4": False,
        "hls_demand": False,
        "rtsp_demand": False,
        "rtmp_demand": False,
        "ts_demand": False,
        "fmp4_demand": False,
        "enable_audio": False,
        "add_mute_audio": False,
        "mp4_as_player": False
    }
    return {**config, **fixed}

def process_zlm_url(zlm_url):
    """
    处理ZLMediaKit URL，提取/zlmediakiturl后面的部分并构造完整URL
    :param camera_info: 摄像头信息字典
    :return: 完整的ZLMediaKit URL
    """
    # 提取/zlmediakiturl后面的部分
    if zlm_url and zlm_url.startswith('/zlmediakiturl'):
        # 分割字符串获取后面的部分
        zlm_url_parts = zlm_url.split('/zlmediakiturl', 1)
        if len(zlm_url_parts) > 1:
            zlm_url_suffix = zlm_url_parts[1]
        else:
            zlm_url_suffix = zlm_url
    else:
        zlm_url_suffix = zlm_url

    return "http://" + ZLM_HOST + ":" + str(ZLM_PORT) + zlm_url_suffix
