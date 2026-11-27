global:
  resolve_timeout: 5m

route:
  receiver: default
  group_by: ['alertname', 'application', 'instance']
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
      - url: '${ALERT_WEBHOOK_URL}'
        send_resolved: true

inhibit_rules:
  - source_matchers: ['alertname="AppDown"']
    target_matchers: ['severity=~"warning|critical"']
    equal: ['instance']
