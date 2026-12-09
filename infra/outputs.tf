output "table_name" {
  value = aws_dynamodb_table.job_applications.name
}

output "table_arn" {
  value = aws_dynamodb_table.job_applications.arn
}

output "local_server_role_arn" {
  value = aws_iam_role.local_server.arn
}
