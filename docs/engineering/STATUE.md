# 现状（本机 vs 服务器）

核对时间：2026-12-12。

线上 `https://simpleyi.site` 与当前仓库的接口行为一致。当天核对过健康检查、学号注册登录、微信登录入口、校园认证、发布、下单、沙箱支付、订单聊天、面交、申诉、举报和白名单。`POST /api/auth/dev-login` 在服务器上返回 404。

接口约定见 [base-API.md](./base-API.md) v1.12。交易、支付、聊天、申诉和原有 AI 按 v1.6.2。纸质书成色评估见该文档 §15。白名单、禁售拦截、模拟发票和模拟配送见 §16。

统一响应是 `{ "code", "message", "data", "traceId" }`。成功时 `code` 为 `OK`。支付回调 `POST /api/pay/notify/mock` 成功时是 `{ "code": "SUCCESS", "message": "OK" }`。  
登录后请求头：`Authorization: Bearer <token>`。  
金额单位是**分**。图片地址拼在 `public-base-url` 上（本机 `http://127.0.0.1:8080`，线上是 `https://simpleyi.site`）。

---

## 两边对照

| | 本机 | 服务器 |
| --- | --- | --- |
| 入口 | `http://127.0.0.1:8080` | `https://simpleyi.site` |
| 代码 | 当前仓库 | `/opt/campus-ershou/campus-ershou.jar`。2026-12-12 的接口与仓库一致 |
| MySQL | `127.0.0.1:3307` / `campus_ershou` | `127.0.0.1:3306` / `ershou`，Flyway 到 V8 |
| 图片 | `.data/files` | `/opt/campus-ershou/files`，公网 `https://simpleyi.site` |

学号邮箱注册、验证码、设密码和 `POST /api/auth/login` 都在。微信登录是 `POST /api/auth/wx-login`，登录后绑定是 `POST /api/auth/wx-bind`。无效 code 返回 400 `WX_LOGIN_FAILED`。

校园认证提交姓名、学号、学院、宿舍楼和校园卡。未通过只能浏览。白名单表为空时，发布和下单不按名单拦截。

下单后未支付是 `PENDING_PAY`。沙箱付款成功后订单为 `PAID`，商品为 `MEETUP`。订单聊天只在待面交和申诉中可发文字。已支付后买卖双方都不能取消。取消或超时之后的成功支付通知记 `MOCK_REFUNDED`，订单保持取消。

单张上传上限 20MB。学生令牌 7 天，管理员令牌 12 小时。

WebSocket 地址是 `/ws/im`。客户端发 `{"type":"PING"}`，服务端回 `{"type":"PONG"}`，token 放在请求头，不放 URL。

---

## 部署记录

2026-12-12 线上接口与仓库当前行为一致。库已有 V7 纸质书、V8 白名单、模拟发票和模拟配送。更早的 jar 仍留在 `/opt/campus-ershou/` 的备份文件里。

2026-11-02 换上当时的分支 A。AI 草稿和报价令牌只放 Redis。旧 jar 留在 `/opt/campus-ershou/campus-ershou.jar.bak-20261102`，旧配置留在 `application-local.yml.bak-20261102`。

2026-10-10 换上带审核和通知的包。Flyway 从 v3 迁到 v4。旧 jar 留在 `bak-20261010`。

2026-10-05：服务器库名和数据库账号没改。邮件 `expose-code` 为 false。图片目录是 `/opt/campus-ershou/files`。JWT、学号 HMAC、文件签名用的是服务器上的密钥。Nginx 转发 `/files/public/`。更早的包留了 `bak-20261005`。
