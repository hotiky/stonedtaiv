import re
import os


def is_valid_value(value):
    """检查值是否合规：
    1. 10位纯数字（如2180301879）
    2. 包含小数点的数字序列（如2019.06181993001807）
    3. 长度在10-20个字符之间（可根据实际情况调整）
    """
    # 检查是否为纯数字且长度为10
    if re.fullmatch(r"\d{10,15}", value):
        return True

    # 检查是否为包含小数点的数字序列
    if re.fullmatch(r"\d+\.\d+", value):
        # 检查总长度在合理范围内
        if 10 <= len(value) <= 20:
            return True

    return False


# 第一步：过滤crop_img文件
valid_entries = []
invalid_files = set()

with open("rec_gt.txt", 'r', encoding='utf-8') as f:
    for line in f:
        # 跳过空行
        line = line.strip()
        if not line:
            continue

        # 分割文件名和值
        parts = line.split("\t")
        if len(parts) < 2:
            # 尝试用空格分割
            parts = line.split(maxsplit=1)
            if len(parts) < 2:
                print(f"跳过无法解析的行: {line}")
                # 尝试从文件名中提取基础名称
                if parts:
                    filename = parts[0]
                    base_name = os.path.basename(filename).rsplit("_crop_", 1)[0]
                    invalid_files.add(base_name + ".jpg")
                continue

        filename, value = parts[0], parts[1]

        # 检查值是否合规
        if is_valid_value(value):
            valid_entries.append(line + "\n")
        else:
            # 提取基础文件名（不含_crop_N）
            base_name = os.path.basename(filename).rsplit("_crop_", 1)[0]
            invalid_files.add(base_name + ".jpg")

# 保存有效的crop_img数据
with open("filtered_rec_gt.txt", "w", encoding='utf-8') as f:
    f.writelines(valid_entries)

# 第二步：过滤gas标注文件
with open("Label.txt", 'r', encoding='utf-8') as fin, \
        open("filtered_Label.txt", "w", encoding='utf-8') as fout:
    for line in fin:
        # 跳过空行
        line = line.strip()
        if not line:
            continue

        parts = line.split("\t", 1)
        if len(parts) < 2:
            print(f"跳过无法解析的标注行: {line}")
            continue

        gas_file, data = parts[0], parts[1]

        # 检查是否在无效文件列表中
        file_name = os.path.basename(gas_file)
        if file_name in invalid_files:
            continue  # 跳过整个无效文件

        fout.write(line + "\n")

print(f"处理完成! 有效crop条目: {len(valid_entries)}, 无效文件: {len(invalid_files)}")
print(f"无效文件示例: {list(invalid_files)[:5] if invalid_files else '无'}")