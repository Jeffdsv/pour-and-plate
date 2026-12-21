# the vault where the app's passwords and keys live, instead of in terraform
resource "azurerm_key_vault" "main" {
  name                       = "pourplate-kv"
  location                   = "northeurope"
  resource_group_name        = azurerm_resource_group.main.name
  tenant_id                  = data.azurerm_client_config.current.tenant_id
  sku_name                   = "standard"
  # who may do what is decided with azure roles, the same way as everywhere else
  rbac_authorization_enabled = true
  # a deleted secret can be restored for 7 days
  soft_delete_retention_days = 7
  purge_protection_enabled   = false
}

# me: may add and change secrets (the one running terraform)
resource "azurerm_role_assignment" "kv_me" {
  scope                = azurerm_key_vault.main.id
  role_definition_name = "Key Vault Secrets Officer"
  principal_id         = data.azurerm_client_config.current.object_id
}

# the backend: may only read secrets, never change them
resource "azurerm_role_assignment" "kv_backend" {
  scope                = azurerm_key_vault.main.id
  role_definition_name = "Key Vault Secrets User"
  principal_id         = azurerm_container_app.backend.identity[0].principal_id
}