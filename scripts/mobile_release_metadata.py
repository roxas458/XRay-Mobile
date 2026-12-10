"""Read the literal Gradle release metadata; never guess version values."""
import re
from pathlib import Path

def metadata(text):
    codes = re.findall(r"^\s*versionCode\s+(\d+)\s*$", text, re.M)
    names = re.findall(r'^\s*versionName\s+"([^"]+)"\s*$', text, re.M)
    if len(codes) != 1 or len(names) != 1:
        raise ValueError("Expected exactly one literal versionCode and versionName")
    code, name = int(codes[0]), names[0]
    if not 0 < code <= 2100000000:
        raise ValueError("Invalid Android versionCode")
    if not re.fullmatch(r"\d+\.\d+\.\d+(?:-rc\.\d+(?:\.\d+)*)?", name):
        raise ValueError("Invalid release versionName")
    artifact = f"XRay-Mobile-{name}-arm64-debug"
    return dict(version_code=str(code), version_name=name,
                artifact_name=artifact, apk_name=artifact + ".apk")

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[1]
    values = metadata((root / "android/app/build.gradle").read_text(encoding="utf-8"))
    for key, value in values.items():
        print(f"{key}={value}")
