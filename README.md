# procurement-assistant

Starting the database:
```powershell
docker compose up -d
```

Starting the backend locally:
```powershell
cd /backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```