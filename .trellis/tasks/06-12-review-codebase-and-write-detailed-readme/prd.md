# PRD: Review 前后端代码并撰写详细 README

## 背景

仓库 README.md 目前只有一行标题（`# TikPhone`），缺少任何项目说明。用户要求：
1. Review 前后端代码（质量、安全、正确性问题汇报给用户）。
2. 撰写一份详细的 README.md（中文），准确反映代码现状。

## 范围

- **后端**：`backend/` 下 7 个 Maven 模块（common / system / crm / sales / inventory / integration / app），Spring Boot 3.3、Java 21、MyBatis-Plus、JWT、Knife4j、Flyway migrations。
- **前端**：`frontend/`，Vue 3 + TypeScript + Vite + Element Plus + Pinia + Vitest。
- **产出 1**：根目录 `README.md` 重写 — 项目简介、功能模块、技术栈、架构、目录结构、快速开始（环境要求 / 数据库 / 启动命令）、配置说明、API 文档入口、测试、默认账号等。
- **产出 2**：code review 发现的问题清单（对话中汇报，不写入 README，README 可含简短 Roadmap/已知限制）。

## 非目标

- 不修改业务代码（review 只汇报，不顺手修）。
- 不引入新的构建/部署设施。

## 验收标准

- README 中的所有命令、端口、路径、版本号与仓库实际内容一致（经事实核查）。
- Review 结论中的问题均经过验证（非臆测），按严重程度分级。
