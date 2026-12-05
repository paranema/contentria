mock_provider "cloudflare" {}

variables {
  account_id          = "0123456789abcdef0123456789abcdef"
  zone_id             = "fedcba9876543210fedcba9876543210"
  media_bucket_name   = "contentria-media-dev"
  media_custom_domain = "images-dev.contentria.com"
  media_cors_allowed_origins = [
    "http://localhost:3000",
    "https://dev.contentria.com",
  ]
  video_queue_name = "contentria-video-transcode-dev"
  video_dlq_name   = "contentria-video-transcode-dev-dlq"
  web_dns_records = {
    dev = {
      name    = "dev.contentria.com"
      type    = "A"
      content = "203.0.113.10"
      proxied = true
      ttl     = 1
    }
  }
}

run "dev_environment_plan" {
  command = plan

  assert {
    condition     = cloudflare_r2_bucket.media.name == "contentria-media-dev" && cloudflare_r2_bucket.media.location == "apac"
    error_message = "R2 버킷은 APAC 리전 힌트와 지정한 버킷명으로 생성되어야 합니다."
  }

  assert {
    condition     = cloudflare_r2_custom_domain.media.domain == "images-dev.contentria.com" && cloudflare_r2_custom_domain.media.min_tls == "1.2" && cloudflare_r2_custom_domain.media.enabled
    error_message = "R2 커스텀 도메인은 TLS 1.2 이상으로 활성화되어야 합니다."
  }

  assert {
    condition = (
      contains(cloudflare_r2_bucket_cors.media.rules[0].allowed.methods, "PUT") &&
      contains(cloudflare_r2_bucket_cors.media.rules[0].allowed.headers, "Content-Type") &&
      contains(cloudflare_r2_bucket_cors.media.rules[0].allowed.origins, "https://dev.contentria.com")
    )
    error_message = "CORS 정책은 프론트엔드 직접 업로드용 PUT 메서드와 Content-Type 헤더를 허용해야 합니다."
  }

  assert {
    condition = (
      length(cloudflare_r2_bucket_lifecycle.media.rules) == 2 &&
      cloudflare_r2_bucket_lifecycle.media.rules[1].conditions.prefix == "raw/" &&
      cloudflare_r2_bucket_lifecycle.media.rules[1].delete_objects_transition.condition.max_age == 604800
    )
    error_message = "raw/ 원본 영상은 7일(604800초) 뒤 자동 삭제되도록 수명 규칙이 설정되어야 합니다."
  }

  assert {
    condition = (
      cloudflare_queue_consumer.video_transcode.type == "http_pull" &&
      cloudflare_queue_consumer.video_transcode.dead_letter_queue == "contentria-video-transcode-dev-dlq" &&
      cloudflare_queue_consumer.video_transcode.settings.max_retries == 3 &&
      cloudflare_queue_consumer.video_transcode.settings.visibility_timeout_ms == 1800000
    )
    error_message = "영상 변환 큐는 http_pull 소비자, 재시도 3회, 가시성 타임아웃 30분(1800000ms), DLQ를 사용해야 합니다."
  }

  assert {
    condition     = cloudflare_r2_bucket_event_notification.video_raw.rules[0].prefix == "raw/"
    error_message = "R2 이벤트 알림은 변환 결과(hls/)의 무한 루프를 막기 위해 반드시 raw/ 접두사 필터를 사용해야 합니다."
  }

  assert {
    condition     = cloudflare_dns_record.web["dev"].name == "dev.contentria.com" && cloudflare_dns_record.web["dev"].proxied
    error_message = "웹 DNS 레코드가 지정한 값으로 계획되어야 합니다."
  }
}

run "reject_weak_tls" {
  command = plan
  variables {
    media_min_tls = "1.0"
  }
  expect_failures = [var.media_min_tls]
}

run "reject_trailing_slash_in_cors_origin" {
  command = plan
  variables {
    media_cors_allowed_origins = ["https://dev.contentria.com/"]
  }
  expect_failures = [var.media_cors_allowed_origins]
}

run "reject_invalid_account_id" {
  command = plan
  variables {
    account_id = "not-a-hex-id"
  }
  expect_failures = [var.account_id]
}
