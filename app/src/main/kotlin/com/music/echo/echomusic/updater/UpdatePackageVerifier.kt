package echo.music.iad1tya.echomusic.updater

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

data class UpdatePackageVerification(val isValid: Boolean, val reason: String)

object UpdatePackageVerifier {
  fun verify(context: Context, apkFile: File): UpdatePackageVerification {
    if (!apkFile.isFile || apkFile.length() < 1024L) {
      return UpdatePackageVerification(false, "Downloaded update is empty or incomplete")
    }
    val packageManager = context.packageManager
    val archive = packageManager.archiveInfo(apkFile)
      ?: return UpdatePackageVerification(false, "Downloaded file is not a valid Android package")
    val installed = packageManager.installedInfo(context.packageName)
      ?: return UpdatePackageVerification(false, "Installed package metadata is unavailable")
    if (archive.packageName != context.packageName) {
      return UpdatePackageVerification(false, "Update package ID does not match MyTunes")
    }
    val archiveCertificates = archive.certificateDigests()
    val installedCertificates = installed.certificateDigests()
    if (archiveCertificates.isEmpty() || archiveCertificates != installedCertificates) {
      return UpdatePackageVerification(false, "Update signing certificate does not match this installation")
    }
    if (archive.versionCodeCompat() <= installed.versionCodeCompat()) {
      return UpdatePackageVerification(false, "Downloaded update is not newer than the installed app")
    }
    return UpdatePackageVerification(true, "Verified")
  }

  private fun PackageManager.archiveInfo(apkFile: File): PackageInfo? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      getPackageArchiveInfo(
        apkFile.absolutePath,
        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
      )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      @Suppress("DEPRECATION")
      getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
    } else {
      @Suppress("DEPRECATION")
      getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
    }

  private fun PackageManager.installedInfo(packageName: String): PackageInfo? =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getPackageInfo(
          packageName,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
      }
    } catch (_: PackageManager.NameNotFoundException) {
      null
    }

  private fun PackageInfo.certificateDigests(): Set<String> {
    val packageSignatures =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        signingInfo?.let { info ->
          if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        }.orEmpty()
      } else {
        @Suppress("DEPRECATION")
        signatures.orEmpty()
      }
    return packageSignatures.mapTo(linkedSetOf()) { signature ->
      MessageDigest.getInstance("SHA-256")
        .digest(signature.toByteArray())
        .joinToString("") { byte -> "%02x".format(byte) }
    }
  }

  private fun PackageInfo.versionCodeCompat(): Long =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) longVersionCode
    else {
      @Suppress("DEPRECATION")
      versionCode.toLong()
    }
}
