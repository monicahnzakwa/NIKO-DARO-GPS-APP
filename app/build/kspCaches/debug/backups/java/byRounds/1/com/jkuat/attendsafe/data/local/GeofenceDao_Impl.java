package com.jkuat.attendsafe.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.jkuat.attendsafe.data.model.GeofenceConfig;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class GeofenceDao_Impl implements GeofenceDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<GeofenceConfig> __insertionAdapterOfGeofenceConfig;

  private final SharedSQLiteStatement __preparedStmtOfDeleteForClass;

  public GeofenceDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfGeofenceConfig = new EntityInsertionAdapter<GeofenceConfig>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `geofence_configs` (`classId`,`lat`,`lng`,`radiusMeters`,`useManual`,`manualLat`,`manualLng`,`locationLabel`,`setByLecturerId`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final GeofenceConfig entity) {
        statement.bindString(1, entity.getClassId());
        statement.bindDouble(2, entity.getLat());
        statement.bindDouble(3, entity.getLng());
        statement.bindDouble(4, entity.getRadiusMeters());
        final int _tmp = entity.getUseManual() ? 1 : 0;
        statement.bindLong(5, _tmp);
        statement.bindDouble(6, entity.getManualLat());
        statement.bindDouble(7, entity.getManualLng());
        statement.bindString(8, entity.getLocationLabel());
        statement.bindString(9, entity.getSetByLecturerId());
        statement.bindLong(10, entity.getUpdatedAt());
      }
    };
    this.__preparedStmtOfDeleteForClass = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM geofence_configs WHERE classId = ?";
        return _query;
      }
    };
  }

  @Override
  public Object upsert(final GeofenceConfig config, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfGeofenceConfig.insert(config);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteForClass(final String classId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteForClass.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, classId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteForClass.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getForClass(final String classId,
      final Continuation<? super GeofenceConfig> $completion) {
    final String _sql = "SELECT * FROM geofence_configs WHERE classId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, classId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<GeofenceConfig>() {
      @Override
      @Nullable
      public GeofenceConfig call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfClassId = CursorUtil.getColumnIndexOrThrow(_cursor, "classId");
          final int _cursorIndexOfLat = CursorUtil.getColumnIndexOrThrow(_cursor, "lat");
          final int _cursorIndexOfLng = CursorUtil.getColumnIndexOrThrow(_cursor, "lng");
          final int _cursorIndexOfRadiusMeters = CursorUtil.getColumnIndexOrThrow(_cursor, "radiusMeters");
          final int _cursorIndexOfUseManual = CursorUtil.getColumnIndexOrThrow(_cursor, "useManual");
          final int _cursorIndexOfManualLat = CursorUtil.getColumnIndexOrThrow(_cursor, "manualLat");
          final int _cursorIndexOfManualLng = CursorUtil.getColumnIndexOrThrow(_cursor, "manualLng");
          final int _cursorIndexOfLocationLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "locationLabel");
          final int _cursorIndexOfSetByLecturerId = CursorUtil.getColumnIndexOrThrow(_cursor, "setByLecturerId");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final GeofenceConfig _result;
          if (_cursor.moveToFirst()) {
            final String _tmpClassId;
            _tmpClassId = _cursor.getString(_cursorIndexOfClassId);
            final double _tmpLat;
            _tmpLat = _cursor.getDouble(_cursorIndexOfLat);
            final double _tmpLng;
            _tmpLng = _cursor.getDouble(_cursorIndexOfLng);
            final float _tmpRadiusMeters;
            _tmpRadiusMeters = _cursor.getFloat(_cursorIndexOfRadiusMeters);
            final boolean _tmpUseManual;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfUseManual);
            _tmpUseManual = _tmp != 0;
            final double _tmpManualLat;
            _tmpManualLat = _cursor.getDouble(_cursorIndexOfManualLat);
            final double _tmpManualLng;
            _tmpManualLng = _cursor.getDouble(_cursorIndexOfManualLng);
            final String _tmpLocationLabel;
            _tmpLocationLabel = _cursor.getString(_cursorIndexOfLocationLabel);
            final String _tmpSetByLecturerId;
            _tmpSetByLecturerId = _cursor.getString(_cursorIndexOfSetByLecturerId);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new GeofenceConfig(_tmpClassId,_tmpLat,_tmpLng,_tmpRadiusMeters,_tmpUseManual,_tmpManualLat,_tmpManualLng,_tmpLocationLabel,_tmpSetByLecturerId,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<GeofenceConfig> observeForClass(final String classId) {
    final String _sql = "SELECT * FROM geofence_configs WHERE classId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, classId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"geofence_configs"}, new Callable<GeofenceConfig>() {
      @Override
      @Nullable
      public GeofenceConfig call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfClassId = CursorUtil.getColumnIndexOrThrow(_cursor, "classId");
          final int _cursorIndexOfLat = CursorUtil.getColumnIndexOrThrow(_cursor, "lat");
          final int _cursorIndexOfLng = CursorUtil.getColumnIndexOrThrow(_cursor, "lng");
          final int _cursorIndexOfRadiusMeters = CursorUtil.getColumnIndexOrThrow(_cursor, "radiusMeters");
          final int _cursorIndexOfUseManual = CursorUtil.getColumnIndexOrThrow(_cursor, "useManual");
          final int _cursorIndexOfManualLat = CursorUtil.getColumnIndexOrThrow(_cursor, "manualLat");
          final int _cursorIndexOfManualLng = CursorUtil.getColumnIndexOrThrow(_cursor, "manualLng");
          final int _cursorIndexOfLocationLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "locationLabel");
          final int _cursorIndexOfSetByLecturerId = CursorUtil.getColumnIndexOrThrow(_cursor, "setByLecturerId");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final GeofenceConfig _result;
          if (_cursor.moveToFirst()) {
            final String _tmpClassId;
            _tmpClassId = _cursor.getString(_cursorIndexOfClassId);
            final double _tmpLat;
            _tmpLat = _cursor.getDouble(_cursorIndexOfLat);
            final double _tmpLng;
            _tmpLng = _cursor.getDouble(_cursorIndexOfLng);
            final float _tmpRadiusMeters;
            _tmpRadiusMeters = _cursor.getFloat(_cursorIndexOfRadiusMeters);
            final boolean _tmpUseManual;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfUseManual);
            _tmpUseManual = _tmp != 0;
            final double _tmpManualLat;
            _tmpManualLat = _cursor.getDouble(_cursorIndexOfManualLat);
            final double _tmpManualLng;
            _tmpManualLng = _cursor.getDouble(_cursorIndexOfManualLng);
            final String _tmpLocationLabel;
            _tmpLocationLabel = _cursor.getString(_cursorIndexOfLocationLabel);
            final String _tmpSetByLecturerId;
            _tmpSetByLecturerId = _cursor.getString(_cursorIndexOfSetByLecturerId);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new GeofenceConfig(_tmpClassId,_tmpLat,_tmpLng,_tmpRadiusMeters,_tmpUseManual,_tmpManualLat,_tmpManualLng,_tmpLocationLabel,_tmpSetByLecturerId,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
