# RailLog ProGuard Rules
-keepattributes *Annotation*
-dontwarn java.lang.invoke.**

# Keep the generated serializers used by backup and Drive JSON; kotlinx.serialization
# supplies general consumer rules, these exact types are the runtime data formats.
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.util.BackupPayload$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.database.entity.DutyEntity$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.domain.model.DutyLeg$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.drive.DriveFile$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.drive.DriveFileList$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.drive.DriveUploadMetadata$$serializer { *; }
-keep,allowoptimization,allowobfuscation class pl.raillog.app.core.database.entity.LocalDateSerializer { *; }
