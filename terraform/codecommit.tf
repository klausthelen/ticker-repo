resource "aws_codecommit_repository" "ticker_repo" {
  repository_name = var.codecommit_repo_name
  description     = "Source repository for the Ticker Dividend Calculator Spring Boot application."
  default_branch  = "main"
}
