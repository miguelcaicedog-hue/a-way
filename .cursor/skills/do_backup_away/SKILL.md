---
name: do_backup_away
description: >-
  Saca un backup lógico de la base PostgreSQL away con pg_dump dentro de Docker
  Compose y lo deja en backups/. Úsala cuando el usuario pida do_backup_away,
  backup, respaldo, copia de seguridad o volcado de la base de datos.
---

# Backup de la base

Ejecuta el backup. No restaures y no borres volcados anteriores.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_backup_away/scripts/backup.ps1
```

2. El script levanta solo el contenedor `postgres` si está detenido, hace `pg_dump -Fc` de la base `away` dentro del contenedor y copia el archivo a `backups/away-AAAA-MM-DD-HHmm.dump`. No uses `>` para sacar el volcado: PowerShell puede dañar el binario.
3. Confirma que el archivo existe y pesa más de cero. Informa la ruta y el tamaño.
4. No subas `backups/` a git. La restauración está en `BACKUP.md` y no forma parte de esta skill.
