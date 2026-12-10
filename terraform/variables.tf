# secrets the apps need, the values live in terraform.tfvars which never goes in git
variable "db_password" {
  description = "Password for the pourplate database user"
  type        = string
  sensitive   = true
}

variable "admin_password" {
  description = "Password for the svent admin account in the app"
  type        = string
  sensitive   = true
}

variable "anthropic_api_key" {
  description = "Claude API key for the AI wine guide"
  type        = string
  sensitive   = true
}