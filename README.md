# 智能家居管理系统 (Swing + Oracle)

一个可运行的 Java Swing 桌面演示，左侧菜单、右侧内容支持 HTML 渲染，包含设备/房间的增删改查和数据看板。Oracle 连接默认指向 `jdbc:oracle:thin:@localhost:1521/XEPDB1`，用户名 `SYSTEM`，密码 `123456`。

## 快速开始
1. 在 Navicat/SQLPlus 中执行当前目录的 `init.sql`，创建表/序列并灌入测试数据（设备 16 条、房间 8 条、场景 3 条）。
2. 准备 Oracle JDBC 驱动，如 `ojdbc8.jar` 并放在当前目录或任意可引用路径。
3. 放置驱动：将 `ojdbc11.jar`（或 `ojdbc8.jar`）放入本目录 `lib/`。
4. 编译（PowerShell，指定 UTF-8 防止中文乱码）：
   ```powershell
   if (!(Test-Path out)) { mkdir out }
   javac -encoding UTF-8 -d out -cp "lib\\ojdbc11.jar" src\\SmartHomeApp.java
   ```
5. 运行：
   ```powershell
   java -cp "out;lib\\ojdbc11.jar" SmartHomeApp
   ```
   若数据库不在本机，编辑 `database.properties` 中的 URL/账号即可，无需重新编译。

## 功能点
- 左侧深色菜单，右侧卡片式内容区，顶部采用 HTML 渲染的仪表和说明。
- 数据看板：总览设备/房间数量、在线/离线/故障数，展示最近活跃设备（HTML 表格渲染）。
- 设备管理：表单 + 表格，支持刷新、添加、更新、删除；设备状态/类型/能耗可编辑；列表实时展示房间关联。
- 房间管理：维护楼层/面积/用途，支持刷新、添加、删除（删除前需解除设备关联）。
- Oracle JDBC 简单封装，使用 `PreparedStatement` 防止注入；示例连接超轻量可直接运行。

## 数据库结构概览
- `ROOMS`：房间信息，序列 `ROOMS_SEQ`
- `DEVICES`：设备信息，序列 `DEVICES_SEQ`，状态枚举 `ONLINE/OFFLINE/FAULT/STANDBY`
- `SCENES` / `SCENE_ACTIONS`：场景及动作示例，序列 `SCENES_SEQ`、`SCENE_ACTIONS_SEQ`

## 其他
- UI 默认跟随系统主题，字体使用微软雅黑/Segoe UI；背景、卡片和按钮均经过配色以呈现“正儿八经的管理系统”风格。
- 若需要切换服务名或端口，请同步调整 `Db.URL`，格式示例：`jdbc:oracle:thin:@<host>:1521/<service>`。
