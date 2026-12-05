# Cloudflare 계정 및 도메인 식별자
# - account_id: Cloudflare 대시보드 URL 또는 R2 개요 화면에서 확인 (32자리 16진수)
# - zone_id: contentria.com 개요 화면 우측 하단 API 섹션에서 확인 (32자리 16진수)
account_id = "00000000000000000000000000000000"
zone_id    = "00000000000000000000000000000000"

media_bucket_name   = "contentria-media-dev"
media_custom_domain = "images-dev.contentria.com"
media_cors_allowed_origins = [
  "http://localhost:3000",
  "https://dev.contentria.com",
]

video_queue_name = "contentria-video-transcode-dev"
video_dlq_name   = "contentria-video-transcode-dev-dlq"

# 이 환경에서 관리할 웹 DNS 레코드 (메일 MX/TXT 등 공용 레코드는 포함하지 않습니다)
web_dns_records = {
  dev = {
    name    = "dev.contentria.com"
    type    = "A"
    content = "203.0.113.10"
    proxied = true
    ttl     = 1
    comment = "AWS dev 클러스터 진입점"
  }
}
