# RuoYi 菜单配置参考示例

以下是从 `cmict_metric` 数据库 `sys_menu` 表中提取的真实菜单配置示例。所有数据来自 MCP 服务器 `指标平台、本体构建器数据库`。

## 表结构

```sql
CREATE TABLE `sys_menu` (
  `menu_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint(20) DEFAULT 0 COMMENT '父菜单ID',
  `order_num` int(4) DEFAULT 0 COMMENT '显示顺序',
  `path` varchar(200) DEFAULT '' COMMENT '路由地址',
  `component` varchar(255) DEFAULT NULL COMMENT '组件路径',
  `query` varchar(255) DEFAULT NULL COMMENT '路由参数',
  `route_name` varchar(50) DEFAULT '' COMMENT '路由名称',
  `is_frame` int(1) DEFAULT 1 COMMENT '是否为外链(0是 1否)',
  `is_cache` int(1) DEFAULT 0 COMMENT '是否缓存(0缓存 1不缓存)',
  `menu_type` char(1) DEFAULT '' COMMENT '菜单类型(M目录 C菜单 F按钮)',
  `visible` char(1) DEFAULT '0' COMMENT '显示状态(0显示 1隐藏)',
  `status` char(1) DEFAULT '0' COMMENT '菜单状态(0正常 1停用)',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(100) DEFAULT '#' COMMENT '菜单图标',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT '' COMMENT '备注',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限表';
```

---

## 一、目录配置 (menu_type = 'M')

目录是顶级菜单容器，parent_id 始终为 0。

### 示例 1：系统管理目录

| 字段 | 值 | 说明 |
|------|-----|------|
| menu_id | 1 | 自增 |
| menu_name | 系统管理 | 菜单名称 |
| parent_id | 0 | 顶级目录 |
| order_num | 1 | 排序 |
| path | system | 路由前缀，用作 URL 前缀 |
| menu_type | M | 目录类型 |
| visible | 0 | 显示 |
| perms | | 目录不需要权限标识 |
| icon | system | 图标名 |

### 示例 2：AI工具目录

| 字段 | 值 | 说明 |
|------|-----|------|
| menu_id | 2011 | 自增 |
| menu_name | AI工具 | 菜单名称 |
| parent_id | 0 | 顶级目录 |
| order_num | 8 | 排序 |
| path | agent | 路由前缀 |
| menu_type | M | 目录类型 |
| visible | 0 | 显示 |
| perms | | 目录不需要权限标识 |
| icon | guide | 图标名 |

### 目录配置模式总结

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, perms, icon, create_by, create_time)
VALUES ('新目录名', 0, 排序号, '路由前缀', NULL, 'M', '0', '', '图标名', 'admin', NOW());
```

- `parent_id` 始终为 `0`
- `component` 为 `NULL`（目录无组件）
- `perms` 为空字符串
- `path` 仅作 URL 前缀，如 `system`、`monitor`、`agent`

---

## 二、页面菜单配置 (menu_type = 'C')

### 示例 1：用户管理（系统管理子目录）

| 字段 | 值 | 说明 |
|------|-----|------|
| menu_id | 100 | 自增 |
| menu_name | 用户管理 | 菜单名称 |
| parent_id | 1 | 父菜单=系统管理 |
| order_num | 1 | 排序 |
| path | user | URL：/system/user |
| component | system/user/index | Vue 组件路径 |
| menu_type | C | 菜单类型 |
| perms | system:user:list | 权限标识 |
| icon | user | 图标 |

### 示例 2：AI问数（AI工具子目录）

| 字段 | 值 | 说明 |
|------|-----|------|
| menu_id | 2014 | 自增 |
| menu_name | AI问数 | 菜单名称 |
| parent_id | 2011 | 父菜单=AI工具 |
| order_num | 3 | 排序 |
| path | ask | URL：/agent/ask |
| component | agent/agentAskData/index | Vue 组件路径 |
| menu_type | C | 菜单类型 |
| is_frame | 1 | 非外链 |
| is_cache | 1 | 缓存页面 |
| status | 0 | 正常 |
| perms | agent:ask:list | 权限标识 |
| icon | international | 图标 |

### 示例 3：MetaSkill管理（AI工具子目录）

| 字段 | 值 | 说明 |
|------|-----|------|
| menu_id | 2013 | 自增 |
| menu_name | MetaSkill管理 | 菜单名称 |
| parent_id | 2011 | 父菜单=AI工具 |
| order_num | 2 | 排序 |
| path | metaSkill | URL：/agent/metaSkill |
| component | agent/metaSkill/index | Vue 组件路径 |
| menu_type | C | 菜单类型 |
| perms | agent:metaSkill:list | 权限标识 |

### 页面菜单配置模式总结

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, is_frame, is_cache, visible, perms, icon, create_by, create_time)
VALUES ('新页面名', 父目录ID, 排序号, '路由路径', '目录/模块/文件名', 'C', 1, 0, '0', '模块:实体:list', '图标名', 'admin', NOW());
```

- `parent_id` = 所属目录的 `menu_id`
- `component` = Vue 组件在 `@/views/` 下的路径（不带 `.vue` 后缀）
- `path` = URL 路由路径，会与父目录 path 拼接
- `perms` = `{模块}:{实体}:list` 格式
- `is_cache`: 0=不缓存(默认), 1=缓存

---

## 三、按钮权限配置 (menu_type = 'F')

按钮权限属于页面菜单，控制页面内具体操作。

### 示例：用户管理的按钮权限

| order_num | menu_name | perms | 说明 |
|-----------|-----------|-------|------|
| 1 | 用户查询 | system:user:query | 查询权限 |
| 2 | 用户新增 | system:user:add | 新增权限 |
| 3 | 用户修改 | system:user:edit | 修改权限 |
| 4 | 用户删除 | system:user:remove | 删除权限 |
| 5 | 用户导出 | system:user:export | 导出权限 |
| 6 | 用户导入 | system:user:import | 导入权限 |

### 示例：角色管理的按钮权限

| order_num | menu_name | perms | 说明 |
|-----------|-----------|-------|------|
| 1 | 角色查询 | system:role:query | 查询权限 |
| 2 | 角色新增 | system:role:add | 新增权限 |
| 3 | 角色修改 | system:role:edit | 修改权限 |
| 4 | 角色删除 | system:role:remove | 删除权限 |
| 5 | 角色导出 | system:role:export | 导出权限 |

### 示例：MetaSkill管理的按钮权限

| order_num | menu_name | perms | 说明 |
|-----------|-----------|-------|------|
| 1 | MetaSkill查询 | agent:metaSkill:query | 查询权限 |
| 2 | MetaSkill新增 | agent:metaSkill:add | 新增权限 |
| 3 | MetaSkill修改 | agent:metaSkill:edit | 修改权限 |
| 4 | MetaSkill删除 | agent:metaSkill:remove | 删除权限 |
| 5 | MetaSkill导出 | agent:metaSkill:export | 导出权限 |

### 按钮权限配置模式总结

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, perms, icon, create_by, create_time)
VALUES
('实体查询', 页面菜单ID, 1, '', '', 'F', '0', '模块:实体:query', '#', 'admin', NOW()),
('实体新增', 页面菜单ID, 2, '', '', 'F', '0', '模块:实体:add',   '#', 'admin', NOW()),
('实体修改', 页面菜单ID, 3, '', '', 'F', '0', '模块:实体:edit',  '#', 'admin', NOW()),
('实体删除', 页面菜单ID, 4, '', '', 'F', '0', '模块:实体:remove','#', 'admin', NOW()),
('实体导出', 页面菜单ID, 5, '', '', 'F', '0', '模块:实体:export','#', 'admin', NOW()),
('实体导入', 页面菜单ID, 6, '', '', 'F', '0', '模块:实体:import','#', 'admin', NOW());
```

- `parent_id` = 所属页面菜单的 `menu_id`（非目录ID）
- `path` 和 `component` 为空字符串
- `perms` = `{模块}:{实体}:{操作}` 格式
- 标准按钮顺序：query(1) → add(2) → edit(3) → remove(4) → export(5) → import(6)
- `icon` 固定为 `#`

---

## 四、完整配置模板

为新增一个业务模块，需要创建：

### 4.1 创建目录 (M)

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('新模块名', 0, 排序号, '路由前缀', NULL, 'M', '0', '0', '', '图标名', 'admin', NOW(), '', NULL, NULL);
```

### 4.2 创建页面菜单 (C)

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, is_frame, is_cache, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
('实体管理',   @parent_dir_id, 1, 'entity',   '模块目录/entity/index',   'C', 1, 0, '0', '0', '模块:entity:list',   '#', 'admin', NOW(), '', NULL, NULL),
('实体设置',   @parent_dir_id, 2, 'setting',  '模块目录/setting/index',  'C', 1, 0, '0', '0', '模块:setting:list',  '#', 'admin', NOW(), '', NULL, NULL);
```

### 4.3 创建按钮权限 (F)

```sql
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
('实体查询',   @page_menu_id, 1, '', '', 'F', '0', '0', '模块:entity:query',  '#', 'admin', NOW(), '', NULL, NULL),
('实体新增',   @page_menu_id, 2, '', '', 'F', '0', '0', '模块:entity:add',    '#', 'admin', NOW(), '', NULL, NULL),
('实体修改',   @page_menu_id, 3, '', '', 'F', '0', '0', '模块:entity:edit',   '#', 'admin', NOW(), '', NULL, NULL),
('实体删除',   @page_menu_id, 4, '', '', 'F', '0', '0', '模块:entity:remove', '#', 'admin', NOW(), '', NULL, NULL),
('实体导出',   @page_menu_id, 5, '', '', 'F', '0', '0', '模块:entity:export', '#', 'admin', NOW(), '', NULL, NULL);
```

---

## 五、ID 分段约定

| ID 范围 | 用途 |
|---------|------|
| 1-200 | RuoYi 框架自带模块（系统管理、系统监控、系统工具等） |
| 500-600 | 若依官网相关 |
| 1000-1100 | Swagger/API 文档 |
| 2000+ | **项目自定义业务模块** |

项目自定义模块从 2000 开始，当前已有：

| menu_id | menu_name | menu_type |
|---------|-----------|-----------|
| 2000 | 数据源 | M |
| 2001 | 数据源管理 | C |
| 2002 | 快捷到达 | M |
| 2003 | 指标管理 | M |
| 2004-2006 | 指标管理子菜单 | C |
| 2007 | 指标服务 | M |
| 2008-2010 | 指标服务子菜单 | C |
| 2011 | AI工具 | M |
| 2012-2014 | AI工具子菜单 | C |
