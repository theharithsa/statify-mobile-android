"""Convert the GeoNames cities500.zip snapshot to a compact offline city directory (CC BY 4.0)."""
import gzip
from pathlib import Path
import struct
import sys
import zipfile

def main(path):
    output=bytearray()
    with zipfile.ZipFile(path).open('cities500.txt') as stream:
        for raw in stream:
            row=raw.decode('utf8').rstrip('\n').split('\t')
            name=row[1].encode('utf8')
            if not 1<len(name)<256 or len(row[8])!=2 or not row[17]:continue
            output.extend(struct.pack('>ffIB',float(row[4]),float(row[5]),int(row[14]),len(name)))
            output.extend(row[8].encode('ascii')+name)
    target=Path(__file__).resolve().parents[1]/'app/src/main/res/raw/city_centres.gz'
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_bytes(gzip.compress(output,compresslevel=7,mtime=0))
    print(target.stat().st_size)

if __name__=='__main__':
    main(sys.argv[1])
