package com.backhaulconnect.shared.infrastructure;

import java.sql.*;
import java.time.*;
import org.hibernate.type.descriptor.*;
import org.hibernate.type.descriptor.java.JavaType;
import org.hibernate.type.descriptor.jdbc.*;

/** DATETIME(6) stores ISO UTC wall time, independent of JVM locale/calendar/timezone. */
public final class UtcInstantJdbcType extends TimestampUtcAsJdbcTimestampJdbcType {
    @Override public <X> ValueBinder<X> getBinder(JavaType<X> javaType) {
        return new BasicBinder<>(javaType,this) {
            private static final long serialVersionUID = 1L;
            private LocalDateTime utc(X value,WrapperOptions options) {
                return LocalDateTime.ofInstant(javaType.unwrap(value,Instant.class,options),ZoneOffset.UTC);
            }
            @Override protected void doBind(PreparedStatement statement,X value,int index,WrapperOptions options) throws SQLException {
                statement.setObject(index,utc(value,options),Types.TIMESTAMP);
            }
            @Override protected void doBind(CallableStatement statement,X value,String name,WrapperOptions options) throws SQLException {
                statement.setObject(name,utc(value,options),Types.TIMESTAMP);
            }
        };
    }
    @Override public <X> ValueExtractor<X> getExtractor(JavaType<X> javaType) {
        return new BasicExtractor<>(javaType,this) {
            private static final long serialVersionUID = 1L;
            private X instant(LocalDateTime value,WrapperOptions options) {
                return value==null ? null : javaType.wrap(value.toInstant(ZoneOffset.UTC),options);
            }
            @Override protected X doExtract(ResultSet result,int index,WrapperOptions options) throws SQLException {
                return instant(result.getObject(index,LocalDateTime.class),options);
            }
            @Override protected X doExtract(CallableStatement statement,int index,WrapperOptions options) throws SQLException {
                return instant(statement.getObject(index,LocalDateTime.class),options);
            }
            @Override protected X doExtract(CallableStatement statement,String name,WrapperOptions options) throws SQLException {
                return instant(statement.getObject(name,LocalDateTime.class),options);
            }
        };
    }
}
