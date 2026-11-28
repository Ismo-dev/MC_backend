package odk.malicompetences.backend.permission.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stocke la permission sous son code officiel (« need:create_manage »), clé du catalogue {@code permission}. */
@Converter
public class CodePermissionConverter implements AttributeConverter<CodePermission, String> {

    @Override
    public String convertToDatabaseColumn(CodePermission permission) {
        return permission == null ? null : permission.code();
    }

    @Override
    public CodePermission convertToEntityAttribute(String code) {
        return code == null ? null : CodePermission.depuisCode(code)
                .orElseThrow(() -> new IllegalStateException("Permission inconnue en base : " + code));
    }
}
