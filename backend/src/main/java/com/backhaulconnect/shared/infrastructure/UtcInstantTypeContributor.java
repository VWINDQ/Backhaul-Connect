package com.backhaulconnect.shared.infrastructure;

import java.time.Instant;
import org.hibernate.boot.model.*;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.java.InstantJavaType;
import org.hibernate.type.internal.BasicTypeImpl;

/** Covers both entity attributes and Instant parameters in native Spring Data queries. */
public final class UtcInstantTypeContributor implements TypeContributor {
    @Override public int ordinal() { return 2000; }
    @Override public void contribute(TypeContributions contributions,ServiceRegistry services) {
        var type = new UtcInstantJdbcType();
        var configuration = contributions.getTypeConfiguration();
        configuration.getJdbcTypeRegistry().addDescriptor(SqlTypes.TIMESTAMP_UTC,type);
        configuration.getBasicTypeRegistry().register(new BasicTypeImpl<>(InstantJavaType.INSTANCE,type),"instant",Instant.class.getName());
    }
}
