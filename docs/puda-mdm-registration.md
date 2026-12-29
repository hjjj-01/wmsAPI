# PDA 登记与 MDM 联动

员工扫描原有充电站二维码，填写姓名、PDA 编号并提交取走/放回即可。不需要仓库登记授权码、员工登录或更换二维码。

- 取走（`已取走`）：登记成功后发送 MDM `enableUse`，解除禁止使用并进入企业桌面。
- 放回（`空闲中`）：登记成功后发送 MDM `lockdown`，禁止使用。
- MDM 返回指令编号表示已下发，页面显示等待设备执行；设备离线、重复编号或联动失败会单独提示，已保存的登记不回滚。目前离线指令不会自动补发。

## 服务端配置

现有联动通道用于 WMS 与 MDM 同机部署，员工端通过原来的 `/api/puda/PdaCommit` 提交，无需新开放员工端口。

WMS 的实际运行配置中设置以下项目（不要用示例文件整体覆盖生产配置）：

```properties
puda.feishu.enabled=false
puda.mdm.enabled=true
puda.mdm.endpoint=http://127.0.0.1:8787/api/pda-registration
puda.mdm.token=${PUDA_MDM_TOKEN:}
```

`PUDA_MDM_TOKEN` 与 MDM 的 `MDM_PUDA_INTEGRATION_TOKEN` 使用相同的至少 32 字符服务端密钥；MDM 的 `MDM_PUDA_INTEGRATION_USER` 指定已有启用账号，具备 `enableUse`、`lockdown` 及对应设备分组权限。这些是服务之间的配置，员工无需获取或输入。

原 `puda.mdm.manual-code` / `PUDA_MDM_MANUAL_CODE` 已移除，不再需要配置。前端不再读取或发送旧手动授权令牌。

发布更新后的前端和 WMS 后端；MDM 端需要之前添加的 `server/puda-registration.js` 及 `server.js` 联动入口。重启相关后端、刷新登记页后生效。PDA 在 MDM 中需按已有编号规则命名（如 `PD-123` 对应登记编号 `123`），唯一匹配且在线。

## 飞书审批通过后

将 WMS 的 `puda.feishu.enabled` 改为 `true`，配置好原有飞书应用参数并重启 WMS，员工刷新页面即可切回飞书扫码、自动识别姓名。后端重新校验飞书身份并使用飞书姓名登记；MDM 仍在登记成功后自动联动。
