terraform {
  required_version = ">= 1.10"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }

  # O bucket vem de backend.hcl (veja backend.hcl.example): terraform init "-backend-config=backend.hcl"
  backend "s3" {
    key          = "applytrack-mcp/terraform.tfstate"
    region       = "us-east-2"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Project   = "applytrack-mcp"
      ManagedBy = "terraform"
    }
  }
}

data "aws_caller_identity" "current" {}
