terraform {
  backend "s3" {
    bucket = "emk-tf-lambda-java-orders-example"
    key = "terraform.tfstate"
    workspace_key_prefix = "workspaces"
    region = "eu-west-3"
  }
}