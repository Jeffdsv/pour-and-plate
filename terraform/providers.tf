# which terraform and which azure plugin this project uses
terraform {
  required_version = ">= 1.5"

  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.0"
    }
  }
}

# talks to azure as the user logged in with az login
# the subscription id comes from the ARM_SUBSCRIPTION_ID environment variable
provider "azurerm" {
  features {}
}