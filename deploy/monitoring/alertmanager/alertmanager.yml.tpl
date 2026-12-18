global:
  resolve_timeout: 5m

route:
  receiver: default
  # 分组按 application + job：原来的 'instance' 对 High5xxRate 永远为空（该规则
  # 经 sum by (application) 已丢掉 instance），会让多条不同应用的告警挤在同一空分组；
  # alertname 由 Alertmanager 隐式加入分组键，无需再写。
  group_by: ['application', 'job']
  group_wait: 30s
  group_interval: 5m
  repeat_interval: 4h
  routes:
    - receiver: default
      matchers: ['severity="critical"']
      repeat_interval: 30m

receivers:
  - name: default
    webhook_configs:
      # 占位地址：本部署没有任何监听者，告警只在 Alertmanager UI(:9093) 可见。
      # 接入生产必须把 .env 的 ALERT_WEBHOOK_URL 换成真实落点（企业微信/钉钉机器人
      # 或 infrabase 的告警接收接口），否则投递必然失败——该失败已由
      # rules/apps.yml 的 AlertmanagerNotificationFailing 规则自监控。
      - url: '${ALERT_WEBHOOK_URL}'
        send_resolved: true

inhibit_rules:
  # 抑制键用 application：AppDown 与同应用的其它告警共享该标签（抓取标签或
  # sum by (application) 保留），原来的 equal: ['instance'] 对 High5xxRate 永不匹配。
  # 不带 application 标签的告警（如中间件 exporter 自身）不会被误抑制。
  - source_matchers: ['alertname="AppDown"']
    target_matchers: ['severity=~"warning|critical"']
    equal: ['application']
