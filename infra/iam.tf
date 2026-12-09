# Papel assumido pelo servidor MCP local, com acesso só à tabela. Assumido a partir do login da
# conta, a sessão é limitada a 1 h (encadeamento de papéis); o SDK renova sozinho.
resource "aws_iam_role" "local_server" {
  name        = "applytrack-local-server"
  description = "Servidor MCP local do applytrack: acesso só à tabela das candidaturas"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
      Action    = "sts:AssumeRole"
    }]
  })
}

# Operações usadas pelo DynamoDbJobApplicationRepository
resource "aws_iam_role_policy" "local_server_table" {
  name = "tabela-candidaturas"
  role = aws_iam_role.local_server.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = [
        "dynamodb:DescribeTable",
        "dynamodb:GetItem",
        "dynamodb:PutItem",
        "dynamodb:DeleteItem",
        "dynamodb:Scan",
      ]
      Resource = aws_dynamodb_table.job_applications.arn
    }]
  })
}
