variable "region" {
  type    = string
  default = "us-east-2"
}

variable "table_name" {
  description = "Deve ser igual a applytrack.dynamodb.table-name no application.yaml"
  type        = string
  default     = "job-applications"
}
