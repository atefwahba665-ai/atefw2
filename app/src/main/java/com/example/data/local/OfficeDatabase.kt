package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CustomerPermissions
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverPermissions
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeePermissions
import com.example.data.model.EmployeeProfile
import com.example.data.model.OfficeSettings
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "office_settings")
data class OfficeSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ownerUser: String,
    val ownerPinHash: String,
    val ownerPhone: String,
    val baseFare: Double,
    val perKmFare: Double,
    val orderSeq: Long,
    val appLogoBase64: String,
    val empDefaultPermsJson: String,
    val drvDefaultPermsJson: String,
    val custDefaultPermsJson: String
) {
    fun toDomain(): OfficeSettings = OfficeSettings(
        ownerUser = ownerUser,
        ownerPinHash = ownerPinHash,
        ownerPhone = ownerPhone,
        baseFare = baseFare,
        perKmFare = perKmFare,
        orderSeq = orderSeq,
        appLogoBase64 = appLogoBase64,
        empDefaultPerms = EmployeePermissions.fromJson(empDefaultPermsJson),
        drvDefaultPerms = DriverPermissions.fromJson(drvDefaultPermsJson),
        custDefaultPerms = CustomerPermissions.fromJson(custDefaultPermsJson)
    )
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val pinHash: String,
    val idFrontBase64: String,
    val idBackBase64: String,
    val activeAccount: Boolean,
    val customPermsJson: String?,
    val createdAt: Long
) {
    fun toDomain(): CustomerProfile = CustomerProfile(
        id = id,
        name = name,
        phone = phone,
        address = address,
        pinHash = pinHash,
        idFrontBase64 = idFrontBase64,
        idBackBase64 = idBackBase64,
        activeAccount = activeAccount,
        customPerms = customPermsJson?.let { CustomerPermissions.fromJson(it) },
        createdAt = createdAt
    )
}

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val notes: String,
    val pinHash: String,
    val photoBase64: String,
    val idFrontBase64: String,
    val idBackBase64: String,
    val activeAccount: Boolean,
    val customPermsJson: String?,
    val createdAt: Long
) {
    fun toDomain(): EmployeeProfile = EmployeeProfile(
        id = id,
        name = name,
        phone = phone,
        address = address,
        notes = notes,
        pinHash = pinHash,
        photoBase64 = photoBase64,
        idFrontBase64 = idFrontBase64,
        idBackBase64 = idBackBase64,
        activeAccount = activeAccount,
        customPerms = customPermsJson?.let { EmployeePermissions.fromJson(it) },
        createdAt = createdAt
    )
}

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val car: String,
    val address: String,
    val pinHash: String,
    val photoBase64: String,
    val idFrontBase64: String,
    val idBackBase64: String,
    val activeAccount: Boolean,
    val customPermsJson: String?,
    val createdAt: Long
) {
    fun toDomain(): DriverProfile = DriverProfile(
        id = id,
        name = name,
        phone = phone,
        car = car,
        address = address,
        pinHash = pinHash,
        photoBase64 = photoBase64,
        idFrontBase64 = idFrontBase64,
        idBackBase64 = idBackBase64,
        activeAccount = activeAccount,
        customPerms = customPermsJson?.let { DriverPermissions.fromJson(it) },
        createdAt = createdAt
    )
}

@Entity(tableName = "orders")
data class DeliveryOrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: Long,
    val source: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val employeeId: String,
    val driverId: String,
    val fromLocation: String,
    val toLocation: String,
    val pickupCoords: String,
    val dropoffCoords: String,
    val distanceKm: Double,
    val customerOffer: Double,
    val fairPrice: Double,
    val total: Double,
    val driverShare: Double,
    val employeeShare: Double,
    val ownerShare: Double,
    val notes: String,
    val negotiationStatus: String,
    val status: String,
    val createdAt: Long
) {
    fun toDomain(): DeliveryOrder = DeliveryOrder(
        id = id,
        orderNumber = orderNumber,
        source = source,
        customerId = customerId,
        customerName = customerName,
        customerPhone = customerPhone,
        customerAddress = customerAddress,
        employeeId = employeeId,
        driverId = driverId,
        fromLocation = fromLocation,
        toLocation = toLocation,
        pickupCoords = pickupCoords,
        dropoffCoords = dropoffCoords,
        distanceKm = distanceKm,
        customerOffer = customerOffer,
        fairPrice = fairPrice,
        total = total,
        driverShare = driverShare,
        employeeShare = employeeShare,
        ownerShare = ownerShare,
        notes = notes,
        negotiationStatus = negotiationStatus,
        status = status,
        createdAt = createdAt
    )
}

@Dao
interface OfficeSettingsDao {
    @Query("SELECT * FROM office_settings WHERE id = 1")
    fun observeSettings(): Flow<OfficeSettingsEntity?>

    @Query("SELECT * FROM office_settings WHERE id = 1")
    suspend fun getSettings(): OfficeSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OfficeSettingsEntity)

    @Query("UPDATE office_settings SET orderSeq = orderSeq + 1 WHERE id = 1")
    suspend fun incrementOrderSeq()

    @Query("UPDATE office_settings SET orderSeq = 1 WHERE id = 1")
    suspend fun resetOrderSeq()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomerEntity)

    @Query("UPDATE customers SET customPermsJson = :permsJson")
    suspend fun applyDefaultPermsToAll(permsJson: String)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EmployeeEntity?

    @Query("SELECT * FROM employees WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmployeeEntity)

    @Query("UPDATE employees SET customPermsJson = :permsJson")
    suspend fun applyDefaultPermsToAll(permsJson: String)

    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM employees")
    suspend fun deleteAll()
}

@Dao
interface DriverDao {
    @Query("SELECT * FROM drivers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DriverEntity>>

    @Query("SELECT * FROM drivers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DriverEntity?

    @Query("SELECT * FROM drivers WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): DriverEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DriverEntity)

    @Query("UPDATE drivers SET customPermsJson = :permsJson")
    suspend fun applyDefaultPermsToAll(permsJson: String)

    @Query("DELETE FROM drivers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM drivers")
    suspend fun deleteAll()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY orderNumber DESC")
    fun observeAll(): Flow<List<DeliveryOrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DeliveryOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DeliveryOrderEntity)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM orders")
    suspend fun deleteAll()
}

@Database(
    entities = [
        OfficeSettingsEntity::class,
        CustomerEntity::class,
        EmployeeEntity::class,
        DriverEntity::class,
        DeliveryOrderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OfficeDatabase : RoomDatabase() {
    abstract fun settingsDao(): OfficeSettingsDao
    abstract fun customerDao(): CustomerDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun driverDao(): DriverDao
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: OfficeDatabase? = null

        fun getInstance(context: Context): OfficeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfficeDatabase::class.java,
                    "atef_wahba_office.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
