# Capacidade provisionada 5/5 fica dentro da cota gratuita do DynamoDB.
resource "aws_dynamodb_table" "job_applications" {
  name           = var.table_name
  billing_mode   = "PROVISIONED"
  read_capacity  = 5
  write_capacity = 5
  hash_key       = "id"

  attribute {
    name = "id"
    type = "S"
  }

  point_in_time_recovery {
    enabled = true
  }

  # Para apagar a tabela (inclusive com terraform destroy), aplicar antes com false.
  deletion_protection_enabled = true
}
