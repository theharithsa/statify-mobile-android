"""Pack the GeoNames cities500 + admin1 snapshot (CC BY 4.0) for offline matching."""
import csv
import gzip
from pathlib import Path
import struct
import sys
import zipfile


def main(path):
    # Use the same revision as the server catalogue. No aliases or private data.
    regions = {}
    with (path.parent / "admin1.txt").open(encoding="utf-8") as source:
        for row in csv.reader(source, delimiter="\t", quoting=csv.QUOTE_NONE):
            regions[row[0]] = row[1]

    areas = {}
    records = bytearray()
    with zipfile.ZipFile(path).open("cities500.txt") as stream:
        for raw in stream:
            row = raw.decode("utf-8").rstrip("\n").split("\t")
            name, country, zone = row[1], row[8], row[17]
            if not (len(country) == 2 and zone and any(c.isalnum() for c in name)):
                continue
            area = (country, zone, regions.get(country + "." + row[10], ""))
            index = areas.setdefault(area, len(areas))
            label = name.encode("utf-8")
            records.extend(struct.pack(">ffIIHB", float(row[4]), float(row[5]),
                                       int(row[14]), int(row[0]), index, len(label)))
            records.extend(label)

    header = bytearray(struct.pack(">HI", len(areas), len(records)))
    for area in areas:
        for text in area:
            label = text.encode("utf-8")
            header.extend(struct.pack(">B", len(label)))
            header.extend(label)
    target = Path(__file__).resolve().parents[1] / "app/src/main/res/raw/city_centres.gz"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(gzip.compress(header + records, compresslevel=7, mtime=0))
    print(len(areas), "areas,", target.stat().st_size, "compressed bytes")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
