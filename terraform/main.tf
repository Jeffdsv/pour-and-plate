# everything pour and plate runs on in azure

resource "azurerm_resource_group" "main" {
  name     = "pour-and-plate"
  location = "swedencentral"
}

# where the logs from both apps end up
resource "azurerm_log_analytics_workspace" "main" {
  name                = "workspace-pourandplate2mC4"
  location            = "northeurope"
  resource_group_name = azurerm_resource_group.main.name
  sku                 = "PerGB2018"
  retention_in_days   = 30

  lifecycle {
    # azure never set this one, so terraform should not try to
    ignore_changes = [local_authentication_enabled]
  }
}

# application insights keeps requests, response times, errors and calls to other services
resource "azurerm_application_insights" "main" {
  name                = "pourplate-insights"
  location            = "northeurope"
  resource_group_name = azurerm_resource_group.main.name
  workspace_id        = azurerm_log_analytics_workspace.main.id
  application_type    = "java"
}

# the database, the smallest burstable size
resource "azurerm_postgresql_flexible_server" "main" {
  name                          = "pourplate-db-ne"
  location                      = "northeurope"
  resource_group_name           = azurerm_resource_group.main.name
  version                       = "18"
  sku_name                      = "B_Standard_B1ms"
  storage_mb                    = 32768
  storage_tier                  = "P4"
  backup_retention_days         = 7
  zone                          = "2"
  public_network_access_enabled = true
  administrator_login           = "pourplate"

  authentication {
    password_auth_enabled         = true
    active_directory_auth_enabled = false
  }

  lifecycle {
    # never reset the password or move the server after the import
    ignore_changes = [administrator_password, zone]
  }
}

# the shared environment both apps run in
resource "azurerm_container_app_environment" "main" {
  name                       = "pourplate-env"
  location                   = "northeurope"
  resource_group_name        = azurerm_resource_group.main.name
  log_analytics_workspace_id = azurerm_log_analytics_workspace.main.id

  workload_profile {
    name                  = "Consumption"
    workload_profile_type = "Consumption"
  }
}

# the spring boot backend, only reachable from inside the environment
resource "azurerm_container_app" "backend" {
  name                         = "backend"
  resource_group_name          = azurerm_resource_group.main.name
  container_app_environment_id = azurerm_container_app_environment.main.id
  revision_mode                = "Single"
  workload_profile_name        = "Consumption"
  max_inactive_revisions       = 100

  # the app's own identity in azure, used to read its secrets from key vault
  identity {
    type = "SystemAssigned"
  }

  # the values live in key vault, the app reads them with its own identity
  # terraform only knows where they are, never what they are
  secret {
    name                = "db-password"
    key_vault_secret_id = "${azurerm_key_vault.main.vault_uri}secrets/db-password"
    identity            = "System"
  }

  secret {
    name                = "admin-password"
    key_vault_secret_id = "${azurerm_key_vault.main.vault_uri}secrets/admin-password"
    identity            = "System"
  }

  secret {
    name                = "anthropic-api-key"
    key_vault_secret_id = "${azurerm_key_vault.main.vault_uri}secrets/anthropic-api-key"
    identity            = "System"
  }

  # where the java agent sends its measurements
  secret {
    name  = "appinsights-connection"
    value = azurerm_application_insights.main.connection_string
  }

  ingress {
    external_enabled           = false
    allow_insecure_connections = true
    target_port                = 8081
    transport                  = "auto"

    traffic_weight {
      latest_revision = true
      percentage      = 100
    }
  }

  template {
    # scale to zero when nobody uses the app
    min_replicas = 0
    max_replicas = 1

    container {
      name   = "backend"
      image  = "ghcr.io/jeffdsv/pour-and-plate-backend:f1d6022"
      cpu    = 0.5
      memory = "1Gi"

      env {
        name  = "SPRING_DATASOURCE_URL"
        value = "jdbc:postgresql://${azurerm_postgresql_flexible_server.main.fqdn}:5432/tasting?sslmode=require"
      }

      env {
        name  = "SPRING_DATASOURCE_USERNAME"
        value = azurerm_postgresql_flexible_server.main.administrator_login
      }

      env {
        name        = "SPRING_DATASOURCE_PASSWORD"
        secret_name = "db-password"
      }

      env {
        name        = "ADMIN_PASSWORD"
        secret_name = "admin-password"
      }

      env {
        name  = "APP_FRONTENDURL"
        value = "https://pourandplate.se"
      }

      env {
        name        = "ANTHROPIC_API_KEY"
        secret_name = "anthropic-api-key"
      }

      env {
        name        = "APPLICATIONINSIGHTS_CONNECTION_STRING"
        secret_name = "appinsights-connection"
      }

      # the name the backend gets in the application insights dashboards
      env {
        name  = "APPLICATIONINSIGHTS_ROLE_NAME"
        value = "backend"
      }

      liveness_probe {
        transport        = "TCP"
        port             = 8081
        interval_seconds = 10
        timeout          = 5
        initial_delay    = 0
      }

      readiness_probe {
        transport               = "TCP"
        port                    = 8081
        interval_seconds        = 5
        timeout                 = 5
        failure_count_threshold = 48
        success_count_threshold = 1
      }

      startup_probe {
        transport               = "TCP"
        port                    = 8081
        initial_delay           = 1
        interval_seconds        = 1
        timeout                 = 3
        failure_count_threshold = 240
      }
    }
  }

  lifecycle {
    # github actions sets a new image tag on every deploy, terraform must not undo it
    ignore_changes = [template[0].container[0].image]
  }
}

# nginx with the react app, the only part open to the internet
resource "azurerm_container_app" "frontend" {
  name                         = "frontend"
  resource_group_name          = azurerm_resource_group.main.name
  container_app_environment_id = azurerm_container_app_environment.main.id
  revision_mode                = "Single"
  workload_profile_name        = "Consumption"
  max_inactive_revisions       = 100

  ingress {
    external_enabled = true
    target_port      = 80
    transport        = "auto"

    traffic_weight {
      latest_revision = true
      percentage      = 100
    }
  }

  template {
    min_replicas = 0
    max_replicas = 1

    container {
      name   = "frontend"
      image  = "ghcr.io/jeffdsv/pour-and-plate-frontend:f1d6022"
      cpu    = 0.25
      memory = "0.5Gi"

      env {
        name  = "BACKEND_URL"
        value = "http://backend"
      }
    }
  }

  lifecycle {
    # github actions sets a new image tag on every deploy, terraform must not undo it
    ignore_changes = [template[0].container[0].image]
  }
}