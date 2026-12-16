"use client";
import { CircleCheck } from "lucide-react";
import { useState } from "react";
export function DocumentField({uploaded,disabled,onClear,onUpload}:{uploaded:boolean;disabled:boolean;onClear:()=>void;onUpload:(kind:string,file:File)=>void}) {
  const [kind,setKind]=useState("CCCD");
  return <div className="document"><label>Loại giấy tờ<select disabled={disabled} value={kind} onChange={e=>{setKind(e.target.value);onClear();}}>
    <option value="CCCD">CCCD</option><option value="PASSPORT">Hộ chiếu</option><option value="BIRTH_CERTIFICATE">Giấy khai sinh</option>
  </select></label><label>Ảnh giấy tờ<input key={kind} disabled={disabled} type="file" accept="image/png,image/jpeg" onChange={e=>{const file=e.target.files?.[0];if(file){onClear();onUpload(kind,file);}}}/></label>
  {uploaded&&<small className="inline"><CircleCheck size={16}/> Đã tải ảnh</small>}</div>;
}
