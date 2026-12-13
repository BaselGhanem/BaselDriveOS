"""Assemble the command-line test build manifest from the same role-specific source sets as Gradle."""
import sys
from pathlib import Path
from xml.etree import ElementTree as ET
flavor, version, code, dst = sys.argv[1:]
assert flavor in ('automotive', 'companion')
ns='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ns)
base=ET.parse('app/src/main/AndroidManifest.xml').getroot()
name='{'+ns+'}name'
for element in ET.parse(f'app/src/{flavor}/AndroidManifest.xml').getroot():
    if element.tag=='application':
        app=base.find('application')
        app.attrib.update(element.attrib)
        for child in element:
            target=next((c for c in app if c.tag==child.tag and child.get(name) and c.get(name)==child.get(name)),None)
            if target is None: app.append(child)
            else:
                target.attrib.update(child.attrib)
                target.extend(child)
    elif element.tag=='queries':
        base.find('queries').extend(element)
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
