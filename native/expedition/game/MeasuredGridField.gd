extends RefCounted
## Candidate for NEW measured fields: reconstruct exact source positions from
## lossless 32-bit elevations. Existing authored PackedScenes are not replaced.
const MAX_SIDE := 400
const HEADER := 48
const MAX_FILE := 1024*1024

static func select_field(id: String) -> Dictionary:
    if (not id.begins_with("mountain-peaks-") and not id.begins_with("mountain-ranges-")) or id.length()>90:
        return {}
    var index: Variant=JSON.parse_string(FileAccess.get_file_as_string("res://generated/measured-grid-fields.json"))
    if not index is Dictionary or not index.get(id) is String:
        return {}
    return _read_field(String(index[id]), id)

## A bounded, named finer focus belongs to an existing measured field.
## It is not a separate roster identity or an untrusted relative path.
static func select_detail(row: Dictionary) -> Dictionary:
    if row.is_empty() or not row.get("field") is Dictionary or not row.get("key") is String or not row.get("site") is String:
        return {}
    var base_key := String(row.key)
    var detail_key: Variant = row.field.get("detailSection")
    if not detail_key is String or detail_key != base_key + "-detail":
        return {}
    var detail := _read_field(String(detail_key), String(row.site))
    if detail.is_empty() or detail.field.get("parentKey") != base_key:
        return {}
    return detail

static func _read_field(key: String, id: String) -> Dictionary:
    var allowed:=RegEx.new()
    allowed.compile("^[a-z0-9-]{1,60}$")
    if allowed.search(key)==null or key.get_file()!=key:
        return {}
    var field: Variant=JSON.parse_string(FileAccess.get_file_as_string("res://field-"+key+".json"))
    if not field is Dictionary or field.get("id")!=id:
        return {}
    # A range may reuse a canonical peak's measured surface without copying pixels
    # or changing either catalog identity. Only direct, verified sharing is allowed.
    var asset_key := key
    if field.has("sharedSourceId"):
        var shared: Variant = field.sharedSourceId
        if not id.begins_with("mountain-ranges-") or not shared is String or not shared.begins_with("mountain-peaks-"):
            return {}
        var index: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://generated/measured-grid-fields.json"))
        if not index is Dictionary or not index.get(shared) is String:
            return {}
        asset_key = String(index[shared])
        if asset_key == key or allowed.search(asset_key)==null or asset_key.get_file()!=asset_key:
            return {}
        var canonical: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://field-"+asset_key+".json"))
        if not canonical is Dictionary or canonical.get("id")!=shared or canonical.has("sharedSourceId"):
            return {}
        for property in ["heightGrid", "reliefTexture", "gridSha256", "heightSha256", "reliefTextureSha256", "boundsWgs84", "sampleSize", "elevationM", "spanX", "spanZ", "yScale", "pins"]:
            if not canonical.has(property) or field.get(property)!=canonical[property]:
                return {}
    elif id.begins_with("mountain-ranges-"):
        return {}
    if field.get("heightGrid")!="field-"+asset_key+"-grid.bin" or field.get("reliefTexture")!="field-"+asset_key+"-relief.bin":
        return {}
    if not field.get("pins") is Array or field.pins.is_empty() or not field.pins[0] is Dictionary or not field.pins[0].get("coord") is Array:
        return {}
    var coord:Array=field.pins[0].coord
    if coord.size()!=2 or not is_finite(float(coord[0])) or not is_finite(float(coord[1])) or absf(float(coord[0]))>180 or absf(float(coord[1]))>90:
        return {}
    return {"key":key,"assetKey":asset_key,"field":field,"site":id}

static func build_field(row: Dictionary, qa: bool=false) -> Node3D:
    if row.is_empty():
        return null
    var key:=String(row.get("assetKey",row.get("key","")))
    var field:Dictionary=row.field
    var filename:=String(field.get("heightGrid",""))
    if filename!="field-"+key+"-grid.bin" or filename.get_file()!=filename:
        return null
    var start:=Time.get_ticks_msec()
    var data:=load_grid("res://"+filename,field)
    var decoded:=Time.get_ticks_msec()
    if data.is_empty():
        return null
    var mesh:=build_mesh(data)
    if mesh==null:
        return null
    var node:=Node3D.new()
    var terrain:=MeshInstance3D.new()
    terrain.mesh=mesh
    node.add_child(terrain)
    if qa:
        print("ATLAS_MEASURED_GRID_READY ",row.site," posts=",data.vertices.size()," decode_ms=",decoded-start," mesh_ms=",Time.get_ticks_msec()-decoded)
    return node

static func load_grid(path: String, field: Dictionary) -> Dictionary:
    var f:=FileAccess.open(path,FileAccess.READ)
    if f==null or f.get_length()<HEADER or f.get_length()>MAX_FILE:
        return {}
    var b:=f.get_buffer(f.get_length())
    f.close()
    if b.slice(0,8).get_string_from_ascii()!="ATLSHGT1":
        return {}
    var w:=b.decode_u16(8)
    var h:=b.decode_u16(10)
    var sx:=b.decode_double(12)
    var sz:=b.decode_double(20)
    var base:=b.decode_double(28)
    var scale:=b.decode_double(36)
    var size:=b.decode_u32(44)
    if w<2 or h<2 or w>MAX_SIDE or h>MAX_SIDE or size!=b.size()-HEADER:
        return {}
    if not is_finite(sx) or not is_finite(sz) or not is_finite(base) or not is_finite(scale):
        return {}
    if sx<=0.0 or sz<=0.0 or sx>10 or sz>10 or scale<=0 or scale>.1 or base < -12000 or base > 10000:
        return {}
    var dims:Variant=field.get("sampleSize",[])
    if not dims is Array or dims.size()!=2 or float(dims[0])!=float(w) or float(dims[1])!=float(h) or not is_equal_approx(float(field.get("spanX",0)),sx) or not is_equal_approx(float(field.get("spanZ",0)),sz) or not is_equal_approx(float(field.get("yScale",0)),scale):
        return {}
    var elevation:Variant=field.get("elevationM",[])
    if not elevation is Array or elevation.size()!=2 or not is_equal_approx(float(elevation[0]),base):
        return {}
    var total:=int(w*h)
    var raw:=b.slice(HEADER).decompress(total*4,FileAccess.COMPRESSION_DEFLATE)
    if raw.size()!=total*4:
        return {}
    var bytes:=PackedByteArray()
    bytes.resize(total*4)
    var positions:=PackedVector3Array()
    positions.resize(total)
    var uvs:=PackedVector2Array()
    uvs.resize(total)
    var max_y:=-INF
    for j in h:
        var previous:=0
        for i in w:
            var k:=j*w+i
            var delta:=int(raw[k]) | (int(raw[k+total])<<8) | (int(raw[k+2*total])<<16) | (int(raw[k+3*total])<<24)
            var word: int=(previous+delta)&0xffffffff
            previous=word
            bytes.encode_u32(k*4,word)
            var meters:=bytes.decode_float(k*4)
            if not is_finite(meters) or meters<base-.0001 or meters>10000:
                return {}
            max_y=maxf(max_y,meters)
            positions[k]=Vector3((float(i)/(w-1)-.5)*sx,(meters-base)*scale,(float(j)/(h-1)-.5)*sz)
            uvs[k]=Vector2(float(i)/(w-1),float(j)/(h-1))
    if not is_equal_approx(max_y,float(elevation[1])):
        return {}
    return {"width":w,"height":h,"vertices":positions,"uvs":uvs,"source":bytes}

static func build_mesh(data:Dictionary) -> ArrayMesh:
    if data.is_empty():return null
    var w:int=data.width
    var h:int=data.height
    var v:PackedVector3Array=data.vertices
    var normals:=PackedVector3Array()
    normals.resize(v.size())
    for j in h:
        for i in w:
            var k:=j*w+i
            # One-sided derivatives at the edges, centered derivatives inside.
            var x:=v[j*w+mini(i+1,w-1)]-v[j*w+maxi(i-1,0)]
            var z:=v[mini(j+1,h-1)*w+i]-v[maxi(j-1,0)*w+i]
            normals[k]=z.cross(x).normalized()
    var indices:=PackedInt32Array()
    indices.resize(6*(w-1)*(h-1))
    var t:=0
    for j in h-1:
        for i in w-1:
            var k:=j*w+i
            indices[t]=k
            indices[t+1]=k+1
            indices[t+2]=k+w
            indices[t+3]=k+1
            indices[t+4]=k+w+1
            indices[t+5]=k+w
            t+=6
    var arrays: Array=[]
    arrays.resize(Mesh.ARRAY_MAX)
    arrays[Mesh.ARRAY_VERTEX]=v
    arrays[Mesh.ARRAY_TEX_UV]=data.uvs
    arrays[Mesh.ARRAY_NORMAL]=normals
    arrays[Mesh.ARRAY_INDEX]=indices
    var mesh:=ArrayMesh.new()
    mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES,arrays)
    return mesh
