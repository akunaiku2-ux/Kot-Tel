# Butuh dari Pengguna

Tidak ada tindakan pengguna yang memblokir pekerjaan C saat ini. Saya tidak akan meminta pengguna menjalankan build, membuat PR, atau memperbaiki CI; verifikasi build Android dilakukan melalui CI.

Item fisik/otoritas yang mungkin diperlukan pada fase rilis (belum memblokir pekerjaan saat ini):

- **Backup signing key:** setelah kunci rilis dibuat, simpan salinan offline yang aman di luar GitHub/komputer build. Keystore tak dapat dipulihkan jika hilang; tanpa itu, update APK tidak dapat menimpa instalasi yang ditandatangani kunci lama.
- **Uji perangkat:** jika tidak ada emulator ARM64 di runner, tes install/launch dan profiling fisik akan dicatat sebagai dilewati. Tidak ada build ABI non-arm64 yang akan dibuat demi tes.
