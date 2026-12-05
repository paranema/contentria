output "media_bucket_name" {
  description = "R2 미디어 버킷 이름입니다(CLOUDFLARE_R2_BUCKET_NAME)."
  value       = cloudflare_r2_bucket.media.name
}

output "media_public_base_url" {
  description = "미디어 공개 기본 URL입니다(MEDIA_PUBLIC_BASE_URL)."
  value       = "https://${cloudflare_r2_custom_domain.media.domain}"
}

output "video_queue_id" {
  description = "영상 변환 작업 큐 ID입니다(contentria-backend-worker 시크릿의 CLOUDFLARE_QUEUE_ID에 반영)."
  value       = cloudflare_queue.video_transcode.queue_id
}

output "video_queue_name" {
  description = "영상 변환 작업 큐 이름입니다."
  value       = cloudflare_queue.video_transcode.queue_name
}

output "video_dlq_id" {
  description = "영상 변환 DLQ ID입니다."
  value       = cloudflare_queue.video_transcode_dlq.queue_id
}

output "video_dlq_name" {
  description = "영상 변환 DLQ 이름입니다."
  value       = cloudflare_queue.video_transcode_dlq.queue_name
}

output "web_dns_records" {
  description = "이 환경에서 관리하는 웹 DNS 레코드 목록입니다."
  value = {
    for key, record in cloudflare_dns_record.web : key => {
      id      = record.id
      name    = record.name
      type    = record.type
      content = record.content
      proxied = record.proxied
    }
  }
}
