"""Assemble the command-line test build manifest from the same role-specific source sets as Gradle."""
import sys
from pathlib import Path
from xml.etree import ElementTree as ET
flavor, version, code, dst = sys.argv[1:]
assert flavor in ('automotive', 'companion')
ns='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ns)
base=ET.parse('app/src/main/AndroidManifest.xml').getroot()
if flavor=='companion':
    overlay=ET.parse('app/src/companion/AndroidManifest.xml').getroot()
    for element in overlay:
        if element.tag=='application':
            base.find('application').extend(element)
        else:
            base.insert(0,element)
package='com.baselghanem.driveos.'+flavor
base.set('package',package)
base.set('{'+ns+'}versionCode',code)
base.set('{'+ns+'}versionName',version)
for e in base.iter():
    for k,v in e.attrib.items():
        e.set(k,v.replace('${applicationId}',package))
Path(dst).write_text(ET.tostring(base,encoding='unicode')+'\n')
