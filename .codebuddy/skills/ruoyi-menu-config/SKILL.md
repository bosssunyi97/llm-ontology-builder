---
name: ruoyi-menu-config
description: |
  This skill provides the complete specification for configuring menus in the
  RuoYi framework's sys_menu table. It should be used when the user needs to
  add, modify, or generate SQL for menu entries (目录 M, 菜单 C, 按钮 F) in
  the sys_menu table of any RuoYi-based project. This includes creating new
  business modules with their directory structure, page menus, and button
  permissions. The skill covers all three menu types, the standard button
  permission ordering convention, ID range allocations, and the full SQL
  INSERT patterns derived from real production data in the cmict_metric
  database.
---

# RuoYi 菜单配置指南

## 概述

本 skill 用于在 RuoYi 框架中配置 `sys_menu` 表数据，涵盖三种菜单类型：目录（M）、页面菜单（C）、按钮权限（F）。所有规则和示例均提取自 `cmict_metric` 生产数据库中的真实配置。

## 使用场景

当用户需要以下操作时触发此 skill：

- 在 RuoYi 项目中新增一个业务模块菜单
- 为现有页面添加按钮权限（查询、新增、修改、删除等）
- 生成 `sys_menu` 的 SQL INSERT 语句
- 理解 RuoYi 菜单层级关系
- 调试或修复菜单显示问题

## 快速参考：三种菜单类型

| 类型 | 代码 | parent_id | path | component | perms | icon |
|------|------|-----------|------|-----------|-------|------|
| 目录 | M | 0 | 路由前缀 | NULL | 空 | 图标名 |
| 菜单 | C | 父目录ID | 路由路径 | 组件路径 | `模块:实体:list` | 图标名 |
| 按钮 | F | 父菜单ID | 空 | 空 | `模块:实体:操作` | `#` |

## 配置流程

### 1. 创建目录 (menu_type = 'M')

目录是顶级菜单容器。参数说明：

- `parent_id`：始终为 `0`
- `path`：用作 URL 路由前缀，如 `system`、`agent`
- `component`：始终为 `NULL`
- `perms`：空字符串
- `icon`：Element UI 图标名，如 `system`、`guide`、`tree`
- `visible`：`'0'`（显示）
- `status`：`'0'`（正常）

```sql
INSERT INTO sys_menu (
  menu_name, parent_id, order_num, path, component,
  menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark
) VALUES (
  '新模块名称', 0, 排序号, '路由前缀', NULL,
  'M', '0', '0', '', '图标名',
  'admin', NOW(), '', NULL, NULL
);
```

### 2. 创建页面菜单 (menu_type = 'C')

页面菜单挂在目录下，是实际可访问的页面。

- `parent_id`：所属目录的 `menu_id`
- `path`：URL 子路径，会与父目录 path 拼接
- `component`：Vue 组件在 `@/views/` 下的路径，**不带 `.vue` 后缀**
- `perms`：格式为 `模块:实体:list`
- `is_frame`：`1`（非外链，默认）
- `is_cache`：`0`（不缓存，默认）或 `1`（缓存）

```sql
INSERT INTO sys_menu (
  menu_name, parent_id, order_num, path, component,
  menu_type, is_frame, is_cache, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark
) VALUES (
  '页面名称', @parent_dir_id, 排序号, '路由子路径', '模块目录/页面文件名',
  'C', 1, 0, '0', '0', '模块:实体:list', '图标名',
  'admin', NOW(), '', NULL, NULL
);
```

**组件路径示例：**

| menu_name | path | component |
|-----------|------|-----------|
| AI问数 | ask | agent/agentAskData/index |
| MetaSkill管理 | metaSkill | agent/metaSkill/index |
| 数据源管理 | dtm | datasource/mgt/index |

### 3. 创建按钮权限 (menu_type = 'F')

按钮权限属于页面菜单，控制增删改查等操作权限。

**标准按钮顺序和 perm 命名规则：**

| order_num | 操作 | perms 格式 | 说明 |
|-----------|------|-----------|------|
| 1 | 查询 | `模块:实体:query` | 列表/查询权限 |
| 2 | 新增 | `模块:实体:add` | 新增权限 |
| 3 | 修改 | `模块:实体:edit` | 修改权限 |
| 4 | 删除 | `模块:实体:remove` | 删除权限 |
| 5 | 导出 | `模块:实体:export` | 导出权限 |
| 6 | 导入 | `模块:实体:import` | 导入权限（可选） |

- `parent_id`：所属**页面菜单**的 `menu_id`（非目录 ID）
- `path` 和 `component`：空字符串 `''`
- `icon`：固定为 `'#'`
- 根据实际需要，按钮权限不必须全部创建，按最小集合添加即可

```sql
INSERT INTO sys_menu (
  menu_name, parent_id, order_num, path, component,
  menu_type, visible, status, perms, icon,
  create_by, create_time, update_by, update_time, remark
) VALUES
('XX查询', @page_menu_id, 1, '', '', 'F', '0', '0', '模块:实体:query',  '#', 'admin', NOW(), '', NULL, NULL),
('XX新增', @page_menu_id, 2, '', '', 'F', '0', '0', '模块:实体:add',    '#', 'admin', NOW(), '', NULL, NULL),
('XX修改', @page_menu_id, 3, '', '', 'F', '0', '0', '模块:实体:edit',   '#', 'admin', NOW(), '', NULL, NULL),
('XX删除', @page_menu_id, 4, '', '', 'F', '0', '0', '模块:实体:remove', '#', 'admin', NOW(), '', NULL, NULL),
('XX导出', @page_menu_id, 5, '', '', 'F', '0', '0', '模块:实体:export', '#', 'admin', NOW(), '', NULL, NULL);
```

## 重要约定

### ID 范围

- **1-200**：RuoYi 框架自带模块
- **2000+**：本项目自定义业务模块
- 新增模块 menu_id 从现有最大 ID 基础上递增

### 命名规范

- `menu_name`：中文，简洁明了
- `path`：小写英文，驼峰或短横线连接
- `component`：相对于 `@/views/` 的路径，目录/文件名（不含 `.vue`）
- `perms`：全小写英文，格式 `模块:实体:操作`，用冒号分隔

### 常见字段默认值

| 字段 | 目录(M) | 菜单(C) | 按钮(F) |
|------|---------|---------|---------|
| visible | '0' | '0' | '0' |
| status | '0' | '0' | '0' |
| is_frame | 不适用 | 1 | 不适用 |
| is_cache | 不适用 | 0 | 不适用 |
| component | NULL | 组件路径 | '' |
| path | 路由前缀 | 路由路径 | '' |
| perms | '' | 模块:实体:list | 模块:实体:操作 |

## 参考资源

完整示例和更详细的配置参考，参见 `references/menu_examples.md`，其中包含从生产数据库提取的真实菜单配置数据。
