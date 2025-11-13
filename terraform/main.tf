# Use account id to ensure name is unique
data "aws_caller_identity" "current" {}

terraform {
  required_version = ">= 1.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  # Uses AWS CLI configuration (aws configure)
  region = "eu-west-3"
}

locals {
  name_prefix = "${var.project_name}-${terraform.workspace}"
  common_tags = {
    Project     = var.project_name
    Environment = terraform.workspace
    ManagedBy   = "terraform"
  }
}

module "s3" {
  source   = "./modules/s3"
  for_each = var.s3_config
  name     = "${var.project_name}-${terraform.workspace}-${each.value.name_suffix}-${data.aws_caller_identity.current.account_id}"
  config   = each.value
  tags     = local.common_tags
}

module "api_gwy" {
  source = "./modules/api_gwy"
  name   = "${local.name_prefix}-${var.api_gwy_name}"
  tags   = local.common_tags
}

module "api_gwy_authorizer" {
  source                   = "./modules/api_gwy_authorizer"
  name                     = "${var.project_name}-${terraform.workspace}-${var.lambda_authorizer_config["lambda_config"].name_suffix}"
  lambda_authorizer_config = var.lambda_authorizer_config["lambda_config"]
  api_gwy_id               = module.api_gwy.id
  api_gwy_arn              = module.api_gwy.execution_arn
  tags                     = local.common_tags
  env_variables = {
    HEADER_API_KEY   = "x-api-key"
    REGION           = "eu-west-3"
    SSM_API_KEY_NAME = "/dev/emk-twin-bedrock/API_KEY"
  }
  # Ensure Lambda waits for the distribution to exist
  depends_on = [module.api_gwy]
}

module "api_gwy_lambda" {
  source        = "./modules/api_gwy_lambda"
  for_each      = var.api_gwy_lambda_config
  name          = "${var.project_name}-${terraform.workspace}-${each.value.name_suffix}"
  config        = each.value
  api_gwy_id    = module.api_gwy.id
  api_gwy_arn   = module.api_gwy.execution_arn
  authorizer_id = module.api_gwy_authorizer.authorizer_id
  tags          = local.common_tags
  env_variables = {
    S3_BUCKET = module.s3["orders"].s3_bucket_id
    REGION    = "eu-west-3"
  }
  # Ensure Lambda waits for the distribution to exist
  depends_on = [module.api_gwy, module.api_gwy_authorizer]
}