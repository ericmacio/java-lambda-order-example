project_name = "lambda-java-orders-example"
api_gwy_name = "api-gwy"
s3_config = {
  "orders" = {
    name_suffix             = "receipts"
    block_public_acls       = true
    block_public_policy     = true
    ignore_public_acls      = true
    restrict_public_buckets = true
    object_ownership_rule   = "BucketOwnerEnforced"
    static_website          = false
  }
}
api_gwy_lambda_config = {
  "api" = {
    name_suffix   = "api"
    filename      = "backend-java/target/orders-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.orders.example.LambdaHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
    routes = ["GET /"]
  },
  "orders" = {
    name_suffix   = "orders"
    filename      = "backend-java/target/orders-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.orders.example.orders.CreateOrderHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
    routes = ["POST /orders"]
  },
  "get_order" = {
    name_suffix   = "getorders"
    filename      = "backend-java/target/orders-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.orders.example.orders.GetOrdersHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
    routes = ["GET /orders", "GET /orders/{id}"]
  }
}
lambda_authorizer_config = {
  "lambda_config" = {
    name_suffix   = "autorizer"
    filename      = "lambda-authorizer-java/target/lambda-authorizer-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.authorizer.LambdaAuthorizerRequest::handleRequest"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonSSMFullAccess"
    ]
  }
}
