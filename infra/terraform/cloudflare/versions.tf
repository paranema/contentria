terraform {
  required_version = ">= 1.7.0, < 2.0.0"

  required_providers {
    cloudflare = {
      source  = "cloudflare/cloudflare"
      version = "~> 5.0"
    }
  }
}

# 인증은 CLOUDFLARE_API_TOKEN 환경 변수로 전달합니다.
provider "cloudflare" {}
