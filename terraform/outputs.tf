output "api_gateway_url" {
  value = module.api_gwy.api_endpoint
}

output "api_gateway_id" {
  value = module.api_gwy.id
}

output "s3_bucketorder_id" {
    value = module.s3["orders"].s3_bucket_id
}

output "lambda_order_api_id" {
  value = module.api_gwy_lambda["api"].id
}

output "lambda_order_orders_id" {
  value = module.api_gwy_lambda["orders"].id
}
