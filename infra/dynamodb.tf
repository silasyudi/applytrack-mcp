# 25/25 é a cota gratuita do DynamoDB, somada entre todas as tabelas da região. A busca lê a tabela inteira
# (cerca de 250 unidades de leitura com algumas centenas de candidaturas).
resource "aws_dynamodb_table" "job_applications" {
  name           = var.table_name
  billing_mode   = "PROVISIONED"
  read_capacity  = 25
  write_capacity = 25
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
