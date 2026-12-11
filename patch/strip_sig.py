import zipfile

# Drop only the APK's own v1 signature files at the top of META-INF; keep everything else,
# including META-INF/versions/9/OSGI-INF/MANIFEST.MF, so the file set stays identical.
drop = {'META-INF/MANIFEST.MF', 'META-INF/KEY0.SF', 'META-INF/KEY0.RSA'}
src, dst = 'patched-raw.apk', 'unsigned-renamed.apk'
kept = 0
with zipfile.ZipFile(src) as z, zipfile.ZipFile(dst, 'w') as o:
    for i in z.infolist():
        n = i.filename
        if n in drop:
            continue
        zi = zipfile.ZipInfo(n, date_time=i.date_time)
        zi.compress_type = i.compress_type
        zi.external_attr = i.external_attr
        zi.internal_attr = i.internal_attr
        zi.create_system = i.create_system
        o.writestr(zi, z.read(n))
        kept += 1
print('kept entries:', kept, '->', dst)
