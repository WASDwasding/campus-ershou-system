# 校园智能二手交易平台 (campus-ershou-system)

对抗赛题目：同题竞技 + 安全攻防。后端 Spring Boot，前端是 `campus-trade/miniprogram` 里的原生微信小程序。

当前进度：接口约定见 [docs/engineering/base-API.md](./docs/engineering/base-API.md) v1.12。学号注册登录和微信登录都已在代码里。线上进程见 [docs/engineering/STATUE.md](./docs/engineering/STATUE.md)。表结构在 [sql/](./sql/)。

本期范围：学号注册登录和微信登录、校园认证、发布与浏览、建议价、下单、沙箱支付、订单内聊天、面交、申诉、通知、商品举报。商品到举报的规则以说明书 V1.6 为准，登录以接口约定为准。AI 只做商品草稿和建议价，建议价不进订单。纸质书在课程1（软件设计与体系结构）里也能发布和浏览。课程2（软件需求工程）只保留纸质书。

环境说明见 [docs/engineering/SETUP.md](./docs/engineering/SETUP.md)。  
小程序默认请求 `https://simpleyi.site`。服务器健康检查：<https://simpleyi.site/api/health>  
小程序：用微信开发者工具打开 `campus-trade/miniprogram`。登录后先选课程。课程1（软件设计与体系结构）包含全部商品，书籍也在里面；课程2（软件需求工程）只看纸质书，订单里不放聊天和申诉。这个选择记在手机上，不改接口。请求的仍是 `https://simpleyi.site`。

前端只跑小程序，连服务器上的后端。后端在本机把接口测通后，由一个人把 jar 部署到服务器并重启，不要把没测完的包传上去。

## 目录

```
backend/        Spring Boot
campus-trade/   前端。小程序在 miniprogram/
sql/            表结构、种子数据、本机 3307 MySQL 脚本
docs/           文档。分类见 docs/README.md
```

| 文档 | 内容 |
| --- | --- |
| [docs/README.md](./docs/README.md) | 文档目录 |
| [docs/engineering/SETUP.md](./docs/engineering/SETUP.md) | 怎么跑起来 |
| [docs/engineering/ARCH.md](./docs/engineering/ARCH.md) | 模块和约定 |
| [docs/engineering/base-API.md](./docs/engineering/base-API.md) | 前后端按此对接的 v1.12 接口约定 |
| [docs/engineering/STATUE.md](./docs/engineering/STATUE.md) | 本机和线上进程的现状 |
| [sql/](./sql/) | 当前库的表结构、初始数据和说明 |

## 协作

仓库是公开的。`main` 已开启分支保护：必须开拉取请求才能合并，不能直接 push，也不能强推或删除。这是个人仓库，GitHub 不能把合并权限只留给管理员；有写入权限的成员仍可以合并拉取请求。按约定，合并前跟管理员说一声。

密钥和微信 AppID 不要提交，只放本地 `application-local.yml` / `.env`。小程序地址在 `campus-trade/miniprogram/utils/config.js`，默认是 `https://simpleyi.site`。临时改成 `127.0.0.1` 时不要提交。`project.config.json` 里的 `appid` 在没有正式 AppID 时保持 `touristappid`。

## 许可证

[MIT](./LICENSE)
