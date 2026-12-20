# lets github actions deploy to azure without any stored password (oidc)
# github gives every workflow run a short-lived signed token, azure checks it against the rule below

# the identity the deploy runs as, it has no password at all
resource "azurerm_user_assigned_identity" "github_deploy" {
  name                = "github-deploy"
  location            = "northeurope"
  resource_group_name = azurerm_resource_group.main.name
}

# the trust rule: only runs on the main branch of my repo may log in as this identity
resource "azurerm_federated_identity_credential" "github_main" {
  name                = "github-main-branch"
  parent_id           = azurerm_user_assigned_identity.github_deploy.id
  issuer              = "https://token.actions.githubusercontent.com"
  audience            = ["api://AzureADTokenExchange"]
  subject             = "repo:Jeffdsv@204071941/pour-and-plate@1424490293:ref:refs/heads/main"
}

# it may only change the two container apps, not the database or anything else
resource "azurerm_role_assignment" "deploy_backend" {
  scope                = azurerm_container_app.backend.id
  role_definition_name = "Contributor"
  principal_id         = azurerm_user_assigned_identity.github_deploy.principal_id
}

resource "azurerm_role_assignment" "deploy_frontend" {
  scope                = azurerm_container_app.frontend.id
  role_definition_name = "Contributor"
  principal_id         = azurerm_user_assigned_identity.github_deploy.principal_id
}

# the ids github needs, they are not secrets
data "azurerm_client_config" "current" {}

output "github_deploy_client_id" {
  value = azurerm_user_assigned_identity.github_deploy.client_id
}

output "azure_tenant_id" {
  value = azurerm_user_assigned_identity.github_deploy.tenant_id
}

output "azure_subscription_id" {
  value = data.azurerm_client_config.current.subscription_id
}