package com.merlinkitsune.starengine.api.content;

/**
 * 可注册内容的稳定标识。
 *
 * <p>id 使用 {@code namespace:path} 形式；注册表只负责保存与查找，不解释 id 的命名空间。
 * 平台适配层可以把同一个 id 映射到物品、方块或数据包条目。
 */
public interface ContentDescriptor {
    String id();
}
