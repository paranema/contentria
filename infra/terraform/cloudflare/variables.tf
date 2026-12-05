variable "account_id" {
  description = "Cloudflare 계정 ID입니다. 대시보드 URL 또는 R2 개요 화면에서 확인할 수 있습니다."
  type        = string

  validation {
    condition     = can(regex("^[0-9a-f]{32}$", var.account_id))
    error_message = "account_id는 32자리 16진수 소문자여야 합니다."
  }
}

variable "zone_id" {
  description = "도메인(contentria.com)이 속한 Cloudflare Zone ID입니다."
  type        = string

  validation {
    condition     = can(regex("^[0-9a-f]{32}$", var.zone_id))
    error_message = "zone_id는 32자리 16진수 소문자여야 합니다."
  }
}

variable "media_bucket_name" {
  description = "이미지·영상 저장용 R2 버킷 이름입니다(dev: contentria-media-dev, prod: contentria-media)."
  type        = string

  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$", var.media_bucket_name))
    error_message = "media_bucket_name은 3~63자의 영문 소문자, 숫자, 하이픈이어야 합니다."
  }
}

variable "media_bucket_location" {
  description = "R2 버킷 위치 힌트입니다(apac, enam, wnam, weur, eeur, oc)."
  type        = string
  default     = "apac"

  validation {
    condition     = contains(["apac", "enam", "wnam", "weur", "eeur", "oc"], var.media_bucket_location)
    error_message = "media_bucket_location은 apac, enam, wnam, weur, eeur, oc 중 하나여야 합니다."
  }
}

variable "media_custom_domain" {
  description = "R2 버킷에 연결할 공개 커스텀 도메인입니다(dev: images-dev.contentria.com, prod: images.contentria.com)."
  type        = string

  validation {
    condition     = can(regex("^[a-z0-9]([a-z0-9.-]*[a-z0-9])?$", var.media_custom_domain))
    error_message = "media_custom_domain은 올바른 도메인 형식이어야 합니다."
  }
}

variable "media_min_tls" {
  description = "R2 커스텀 도메인에 허용할 최소 TLS 버전입니다."
  type        = string
  default     = "1.2"

  validation {
    condition     = contains(["1.2", "1.3"], var.media_min_tls)
    error_message = "보안을 위해 media_min_tls는 1.2 또는 1.3이어야 합니다."
  }
}

variable "media_cors_allowed_origins" {
  description = "R2 직접 업로드(PUT) 및 미디어 조회(GET/HEAD)를 허용할 Origin 목록입니다."
  type        = list(string)

  validation {
    condition = length(var.media_cors_allowed_origins) > 0 && alltrue([
      for origin in var.media_cors_allowed_origins :
      can(regex("^https?://[^/]+$", origin))
    ])
    error_message = "media_cors_allowed_origins에는 http:// 또는 https://로 시작하고 끝 슬래시가 없는 Origin을 하나 이상 입력해야 합니다."
  }
}

variable "raw_video_retention_days" {
  description = "변환 실패·중단된 영상 원본(raw/) 객체를 R2 수명 규칙으로 자동 삭제할 보관 일수입니다."
  type        = number
  default     = 7

  validation {
    condition     = var.raw_video_retention_days >= 1 && var.raw_video_retention_days <= 365 && floor(var.raw_video_retention_days) == var.raw_video_retention_days
    error_message = "raw_video_retention_days는 1~365 사이의 정수여야 합니다."
  }
}

variable "multipart_abort_days" {
  description = "완료되지 않은 멀티파트 업로드를 자동 중단할 일수입니다."
  type        = number
  default     = 7

  validation {
    condition     = var.multipart_abort_days >= 1 && var.multipart_abort_days <= 365 && floor(var.multipart_abort_days) == var.multipart_abort_days
    error_message = "multipart_abort_days는 1~365 사이의 정수여야 합니다."
  }
}

variable "video_queue_name" {
  description = "R2 raw/ 영상 업로드 알림을 받을 Cloudflare Queue 이름입니다."
  type        = string

  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9-]{0,62}$", var.video_queue_name))
    error_message = "video_queue_name은 영문 소문자, 숫자, 하이픈(최대 63자)이어야 합니다."
  }
}

variable "video_dlq_name" {
  description = "재시도 한도를 초과한 영상 변환 메시지를 보관할 Dead Letter Queue 이름입니다."
  type        = string

  validation {
    condition     = can(regex("^[a-z0-9][a-z0-9-]{0,62}$", var.video_dlq_name))
    error_message = "video_dlq_name은 영문 소문자, 숫자, 하이픈(최대 63자)이어야 합니다."
  }
}

variable "video_queue_max_retries" {
  description = "영상 변환 큐 메시지의 최대 재시도 횟수입니다. 초과 시 DLQ로 이동합니다."
  type        = number
  default     = 3

  validation {
    condition     = var.video_queue_max_retries >= 1 && var.video_queue_max_retries <= 10 && floor(var.video_queue_max_retries) == var.video_queue_max_retries
    error_message = "video_queue_max_retries는 1~10 사이의 정수여야 합니다."
  }
}

variable "video_queue_visibility_timeout_ms" {
  description = "HTTP pull 소비자가 가져간 메시지의 가시성 타임아웃(밀리초)입니다. 기본값은 30분(1800000ms)입니다."
  type        = number
  default     = 1800000

  validation {
    condition     = var.video_queue_visibility_timeout_ms >= 60000 && var.video_queue_visibility_timeout_ms <= 43200000
    error_message = "video_queue_visibility_timeout_ms는 60000(1분) ~ 43200000(12시간) 사이여야 합니다."
  }
}

variable "web_dns_records" {
  description = "이 환경에서 관리할 웹 DNS 레코드 맵입니다. 메일(MX/TXT) 등 공용 레코드는 포함하지 않습니다."
  type = map(object({
    name    = string
    type    = string
    content = string
    proxied = optional(bool, true)
    ttl     = optional(number, 1)
    comment = optional(string)
  }))
  default = {}
}
