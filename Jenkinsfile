pipeline {
    agent any

    environment {
        POSTGRES_CRED = credentials('pw44s_postgres')
        POSTGRES_USER = "${POSTGRES_CRED_USR}"
        POSTGRES_PASSWORD = "${POSTGRES_CRED_PSW}"

        STORAGE_CRED = credentials('pw44s_storage')
        STORAGE_ACCESS_KEY = "${STORAGE_CRED_USR}"
        STORAGE_SECRET_KEY = "${STORAGE_CRED_PSW}"

        GOOGLE_CLIENT_ID = credentials('pw44s_google_client_id')

        API_HOST = 'api.seudominio.com.br'
        APP_HOST = 'seudominio.com.br'
        PUBLIC_API_URL = 'https://api.seudominio.com.br'
    }

    stages {
        stage('Docker Compose UP') {
            steps {
                sh 'docker compose -f docker-compose.yml -f docker-compose.traefik.yml up -d --build'
            }
        }
    }
}
