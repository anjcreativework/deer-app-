const CORS={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Methods":"GET,POST,OPTIONS","Access-Control-Allow-Headers":"Authorization,Content-Type","Cache-Control":"no-store"};
const j=(x,s=200)=>new Response(JSON.stringify(x),{status:s,headers:{...CORS,"Content-Type":"application/json; charset=utf-8"}});
const id=()=>crypto.randomUUID();

const b64u=(bytes)=>{let s="";for(const x of bytes)s+=String.fromCharCode(x);return btoa(s).split("+").join("-").split("/").join("_").replace(/=+$/,"");};
const unb64u=(s)=>{const v=s.split("-").join("+").split("_").join("/");return Uint8Array.from(atob(v+"=".repeat((4-v.length%4)%4)),c=>c.charCodeAt(0));};
async function encryptPayout(env,value){if(!env.PAYOUT_ENCRYPTION_KEY)throw new Error("PAYOUT_KEY_MISSING");const iv=crypto.getRandomValues(new Uint8Array(12));const data=new TextEncoder().encode(JSON.stringify(value));const encrypted=await crypto.subtle.encrypt({name:"AES-GCM",iv},env.PAYOUT_ENCRYPTION_KEY,data);return "v1."+b64u(iv)+"."+b64u(new Uint8Array(encrypted));}
async function decryptPayout(env,value){if(!env.PAYOUT_ENCRYPTION_KEY||typeof value!=="string")throw new Error("PAYOUT_KEY_MISSING");const parts=value.split(".");if(parts.length!==3||parts[0]!=="v1")throw new Error("INVALID_CIPHERTEXT");const plain=await crypto.subtle.decrypt({name:"AES-GCM",iv:unb64u(parts[1])},env.PAYOUT_ENCRYPTION_KEY,unb64u(parts[2]));return JSON.parse(new TextDecoder().decode(plain));}

async function auth(req){
 const m=(req.headers.get("Authorization")||"").match(/^Bearer\s+(.+)$/i);
 if(!m||m[1].length>10000)return null;
 let claims;
 try{
  const part=m[1].split(".")[1];if(!part)return null;
  const b=part.replace(/-/g,"+").replace(/_/g,"/");
  claims=JSON.parse(atob(b+"=".repeat((4-b.length%4)%4)));
 }catch{return null;}
 const now=Math.floor(Date.now()/1000);
 if(claims.aud!=="deer-android-new"||claims.iss!=="https://securetoken.google.com/deer-android-new"||typeof claims.sub!=="string"||!claims.sub||claims.sub.length>128||!Number.isFinite(claims.exp)||claims.exp<=now||!Number.isFinite(claims.iat)||claims.iat>now+60)return null;
 try{
  const r=await fetch("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=AIzaSyD9Hn0U0TZdP4sKyvtL509WppVoBzktFIw",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({idToken:m[1]})});
  if(!r.ok)return null;
  const u=(await r.json()).users?.[0];
  return u&&!u.disabled&&u.localId===claims.sub?{...u,idToken:m[1],tokenEmailVerified:claims.email_verified===true}:null;
 }catch{return null;}
}
async function admin(env,u,roles=["owner","admin","reviewer","finance"]){if(!u)return null;return await env.DB.prepare("SELECT role,status FROM survey_admins WHERE uid=?").bind(u.localId).first().then(x=>x&&x.status==="active"&&roles.includes(x.role)?x:null);}
function derToP1363(input){
 const b=input instanceof Uint8Array?input:new Uint8Array(input);let i=0;
 if(b[i++]!==0x30)return null;let n=b[i++];if(n&0x80){const c=n&0x7f;if(c<1||c>2||i+c>b.length)return null;n=0;for(let k=0;k<c;k++)n=(n<<8)|b[i++];}
 if(i+n!==b.length||b[i++]!==0x02)return null;const rl=b[i++],r=b.slice(i,i+rl);i+=rl;
 if(b[i++]!==0x02)return null;const sl=b[i++],s=b.slice(i,i+sl);i+=sl;if(i!==b.length)return null;
 const norm=x=>{while(x.length>1&&x[0]===0)x=x.slice(1);return x;};const rr=norm(r),ss=norm(s);const size=Math.max(rr.length,ss.length);
 if(![32,48,66].includes(size)||rr.length>size||ss.length>size)return null;
 const out=new Uint8Array(size*2);out.set(rr,size-rr.length);out.set(ss,size*2-ss.length);return out;
}
async function verifyAdmobSSV(url,env){
 const query=url.search.startsWith("?")?url.search.slice(1):url.search;
 const sigIndex=query.indexOf("signature=");
 if(sigIndex<=0||query[sigIndex-1]!=="&")return false;
 const signed=query.slice(0,sigIndex-1);
 const params=new URLSearchParams(query),keyId=params.get("key_id"),sig=params.get("signature");
 if(!keyId||!sig||!signed)return false;
 async function loadKeys(kind){
  const cacheKey="admob-ssv-keys-"+kind;
  let keys;try{keys=await env.KEYS?.get(cacheKey,"json")}catch{}
  if(keys?.keys?.length)return keys;
  const endpoint=kind==="test"?"https://www.gstatic.com/admob/reward/verifier-keys-test.json":"https://www.gstatic.com/admob/reward/verifier-keys.json";
  const response=await fetch(endpoint);if(!response.ok)return null;
  keys=await response.json();if(!Array.isArray(keys.keys))return null;
  try{await env.KEYS?.put(cacheKey,JSON.stringify(keys),{expirationTtl:3600})}catch{}
  return keys;
 }
 let entry=null;
 for(const kind of ["prod","test"]){
  const keys=await loadKeys(kind);
  entry=(keys?.keys||[]).find(k=>String(k.keyId)===String(keyId));
  if(entry)break;
 }
 if(!entry?.base64)return false;
 try{
  const encoded=sig.replace(/-/g,"+").replace(/_/g,"/");
  const der=Uint8Array.from(atob(encoded+"=".repeat((4-encoded.length%4)%4)),c=>c.charCodeAt(0));
  const rawSig=derToP1363(der);if(!rawSig)return false;
  const curve=rawSig.length===64?"P-256":rawSig.length===96?"P-384":rawSig.length===132?"P-521":null;
  if(!curve)return false;
  const keyBytes=Uint8Array.from(atob(entry.base64),c=>c.charCodeAt(0));
  const publicKey=await crypto.subtle.importKey("spki",keyBytes,{name:"ECDSA",namedCurve:curve},false,["verify"]);
  return await crypto.subtle.verify({name:"ECDSA",hash:curve==="P-256"?"SHA-256":curve==="P-384"?"SHA-384":"SHA-512"},publicKey,rawSig,new TextEncoder().encode(signed));
 }catch{return false;}
}
async function audit(env,uid,action,type,eid,details={}){await env.DB.prepare("INSERT INTO survey_audit_log(audit_id,actor_uid,action,entity_type,entity_id,created_at,details_json) VALUES(?,?,?,?,?,?,?)").bind(id(),uid,action,type,eid,Date.now(),JSON.stringify(details)).run();}
export default {async fetch(req,env){const u=new URL(req.url),p=u.pathname;if(req.method==="OPTIONS")return new Response(null,{headers:CORS});

// Public delivery for product and community images. Uploads remain authenticated.
if(p.startsWith("/media/")&&req.method==="GET"){
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 let key;try{key=decodeURIComponent(p.slice("/media/".length))}catch{return j({error:"INVALID_MEDIA_KEY"},400)}
 if(!key||key.includes("..")||key.includes("\\\\")||!(key.startsWith("marketplace/")||key.startsWith("communities/")))return j({error:"INVALID_MEDIA_KEY"},400);
 const object=await env.MEDIA.get(key);
 if(!object)return j({error:"MEDIA_NOT_FOUND"},404);
 const headers=new Headers(CORS);object.writeHttpMetadata(headers);headers.set("ETag",object.httpEtag);
 headers.set("Cache-Control","public, max-age=31536000, immutable");headers.set("X-Content-Type-Options","nosniff");
 return new Response(object.body,{status:200,headers});
}
if(p==="/v1/media/upload"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 const scope=u.searchParams.get("scope"),prefixes={"marketplace":"marketplace","community-cover":"communities","community-avatar":"communities","community-post":"communities","community-video":"communities"};
 if(!Object.prototype.hasOwnProperty.call(prefixes,scope))return j({error:"INVALID_UPLOAD_SCOPE"},400);
 const mime=(req.headers.get("Content-Type")||"").split(";")[0].trim().toLowerCase();
 const imageExtensions={"image/jpeg":"jpg","image/png":"png","image/webp":"webp"};
 const videoExtensions={"video/mp4":"mp4","video/webm":"webm"};
 const isVideo=scope==="community-video";
 const extensions=isVideo?videoExtensions:imageExtensions;
 if(!Object.prototype.hasOwnProperty.call(extensions,mime))return j({error:isVideo?"UNSUPPORTED_VIDEO_TYPE":"UNSUPPORTED_IMAGE_TYPE"},415);
 const maxBytes=isVideo?50*1024*1024:8*1024*1024;
 const length=Number(req.headers.get("Content-Length")||0);
 if(length>maxBytes)return j({error:"MEDIA_TOO_LARGE",maxBytes},413);
 const bytes=await req.arrayBuffer();
 if(bytes.byteLength===0||bytes.byteLength>maxBytes)return j({error:"INVALID_MEDIA_SIZE",maxBytes},413);
 const folder=scope==="marketplace"?"marketplace":scope==="community-cover"?"covers":scope==="community-post"?"posts":scope==="community-video"?"videos":"avatars";
 const key=scope==="marketplace"
  ? "marketplace/"+user.localId+"/"+id()+"."+extensions[mime]
  : "communities/"+user.localId+"/"+folder+"/"+id()+"."+extensions[mime];
 try{
  await env.MEDIA.put(key,bytes,{httpMetadata:{contentType:mime,cacheControl:"public, max-age=31536000, immutable"},customMetadata:{ownerUid:user.localId,scope}});
 }catch(error){console.error("R2_MEDIA_UPLOAD_FAILED",String(error));return j({error:"MEDIA_UPLOAD_FAILED",message:"Could not save the image. Please try again."},503);}
 const imageUrl=u.origin+"/media/"+key.split("/").map(encodeURIComponent).join("/");
 return j({ok:true,key,url:imageUrl,contentType:mime,size:bytes.byteLength},201);
}
// Private HTML5 game ZIP submissions. Only the publisher or a verified DEER admin can access them.
async function isDeerGameAdmin(user){
 if(user?.tokenEmailVerified&&user.email==="asampathdk@gmail.com")return true;
 if(!user?.idToken||!user?.localId)return false;
 try{
  const endpoint="https://firestore.googleapis.com/v1/projects/deer-android-new/databases/(default)/documents/admins/"+encodeURIComponent(user.localId);
  const response=await fetch(endpoint,{headers:{Authorization:"Bearer "+user.idToken}});
  return response.ok;
 }catch{return false;}
}

function gameRow(row){
 return {id:row.id,title:row.title,description:row.description,category:row.category,
 publisherId:row.publisher_id,publisherName:row.publisher_name,sourceType:row.source_type,
 sourceUrl:row.source_url,zipObject:row.zip_object,playUrl:row.play_url,status:row.status,
 iconUrl:row.icon_url,playCount:row.play_count,createdAt:row.created_at,updatedAt:row.updated_at};
}
if(p==="/v1/games"&&req.method==="GET"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 const scope=u.searchParams.get("scope")||"public";
 let rows;
 if(scope==="admin"){
  if(!await isDeerGameAdmin(user))return j({error:"FORBIDDEN"},403);
  rows=await env.DB.prepare("SELECT * FROM html5_games ORDER BY CASE status WHEN 'pending' THEN 0 ELSE 1 END, created_at DESC LIMIT 300").all();
 }else if(scope==="mine"){
  rows=await env.DB.prepare("SELECT * FROM html5_games WHERE publisher_id=? ORDER BY created_at DESC LIMIT 200").bind(user.localId).all();
 }else{
  rows=await env.DB.prepare("SELECT * FROM html5_games WHERE status='approved' ORDER BY created_at DESC LIMIT 300").all();
 }
 return j({games:(rows.results||[]).map(gameRow)});
}
if(p==="/v1/games"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 let b;try{b=await req.json()}catch{return j({error:"INVALID_JSON"},400)}
 const title=String(b.title||"").trim(),description=String(b.description||"").trim();
 const category=String(b.category||""),sourceUrl=String(b.sourceUrl||"").trim();
 const zipObject=String(b.zipObject||"").trim(),iconUrl=String(b.iconUrl||"").trim();
 const publisherName=String(b.publisherName||"").trim();
 if(title.length<2||title.length>70||description.length<1||description.length>400)return j({error:"INVALID_GAME_DETAILS"},400);
 if(!["Arcade","Puzzle","Racing","Strategy","Casual"].includes(category))return j({error:"INVALID_CATEGORY"},400);
 if(!publisherName||publisherName.length>160)return j({error:"PUBLISHER_NAME_REQUIRED"},400);
 if(sourceUrl&&(!/^https:\/\//i.test(sourceUrl)||sourceUrl.length>2048))return j({error:"INVALID_HTTPS_URL"},400);
 if(zipObject&&(!zipObject.startsWith("html5_game_submissions/"+user.localId+"/")||zipObject.length>500))return j({error:"INVALID_PRIVATE_ZIP_KEY"},400);
 if(!sourceUrl&&!zipObject)return j({error:"GAME_SOURCE_REQUIRED"},400);
 if(iconUrl&&(!iconUrl.startsWith("https://")||iconUrl.length>1000))return j({error:"INVALID_ICON_URL"},400);
 const idValue=id(),now=Date.now(),sourceType=zipObject?(sourceUrl?"both":"zip"):"url";
 try{
  await env.DB.prepare("INSERT INTO html5_games(id,title,description,category,publisher_id,publisher_name,source_type,source_url,zip_object,play_url,status,icon_url,play_count,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,'pending',?,0,?,?)")
   .bind(idValue,title,description,category,user.localId,publisherName,sourceType,sourceUrl,zipObject,"",iconUrl,now,now).run();
  const row=await env.DB.prepare("SELECT * FROM html5_games WHERE id=?").bind(idValue).first();
  return j({ok:true,game:gameRow(row)},201);
 }catch(error){console.error("HTML5_GAME_CREATE_FAILED",String(error));return j({error:"GAME_SAVE_FAILED",message:"Could not save game submission."},500);}
}
let gameMatch=p.match(/^\/v1\/games\/([^/]+)(?:\/(review|play))?$/);
if(gameMatch){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 const gameId=decodeURIComponent(gameMatch[1]),action=gameMatch[2]||"";
 const row=await env.DB.prepare("SELECT * FROM html5_games WHERE id=?").bind(gameId).first();
 if(!row)return j({error:"GAME_NOT_FOUND"},404);
 if(action==="play"&&req.method==="POST"){
  if(row.status!=="approved")return j({error:"GAME_NOT_AVAILABLE"},403);
  await env.DB.prepare("UPDATE html5_games SET play_count=play_count+1,last_played_at=?,updated_at=? WHERE id=? AND status='approved'").bind(Date.now(),Date.now(),gameId).run();
  return j({ok:true});
 }
 const adminUser=await isDeerGameAdmin(user);
 if(req.method==="DELETE"){
  if(!adminUser&&row.publisher_id!==user.localId)return j({error:"FORBIDDEN"},403);
  await env.DB.prepare("DELETE FROM html5_games WHERE id=?").bind(gameId).run();
  return j({ok:true});
 }
 if(action==="review"&&req.method==="POST"){
  if(!adminUser)return j({error:"FORBIDDEN"},403);
  let b;try{b=await req.json()}catch{return j({error:"INVALID_JSON"},400)}
  const status=String(b.status||""),playUrl=String(b.playUrl||"").trim();
  if(!["approved","rejected","suspended"].includes(status))return j({error:"INVALID_STATUS"},400);
  if(status==="approved"&&!/^https:\/\/[^/]+(?:\/.*)?$/i.test(playUrl))return j({error:"APPROVED_HTTPS_URL_REQUIRED"},400);
  await env.DB.prepare("UPDATE html5_games SET status=?,play_url=?,reviewed_by=?,updated_at=? WHERE id=?").bind(status,status==="approved"?playUrl:"",user.localId,Date.now(),gameId).run();
  return j({ok:true});
 }
 return j({error:"METHOD_NOT_ALLOWED"},405);
}
if(p==="/v1/games/zip"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 const mime=(req.headers.get("Content-Type")||"").split(";")[0].trim().toLowerCase();
 if(!["application/zip","application/x-zip-compressed","application/octet-stream"].includes(mime))return j({error:"UNSUPPORTED_ZIP_TYPE"},415);
 const length=Number(req.headers.get("Content-Length")||0);
 if(length>50*1024*1024)return j({error:"ZIP_TOO_LARGE",maxBytes:50*1024*1024},413);
 const bytes=new Uint8Array(await req.arrayBuffer());
 if(bytes.length<4||bytes.length>50*1024*1024)return j({error:"INVALID_ZIP_SIZE"},413);
 const zipSignature=bytes[0]===0x50&&bytes[1]===0x4b&&(
  (bytes[2]===0x03&&bytes[3]===0x04)||(bytes[2]===0x05&&bytes[3]===0x06)||(bytes[2]===0x07&&bytes[3]===0x08));
 if(!zipSignature)return j({error:"INVALID_ZIP_SIGNATURE"},415);
 const rawName=u.searchParams.get("name")||"game.zip";
 const safeName=rawName.replace(/[^A-Za-z0-9._-]/g,"_").slice(0,100).replace(/^\.+/,"")||"game.zip";
 const key="html5_game_submissions/"+user.localId+"/"+Date.now()+"_"+id()+"_"+(safeName.toLowerCase().endsWith(".zip")?safeName:safeName+".zip");
 try{
  await env.MEDIA.put(key,bytes,{httpMetadata:{contentType:"application/zip",cacheControl:"private, no-store"},customMetadata:{ownerUid:user.localId,kind:"html5-game-submission",originalName:safeName}});
 }catch(error){console.error("R2_GAME_ZIP_UPLOAD_FAILED",String(error));return j({error:"ZIP_UPLOAD_FAILED",message:"Could not save the game ZIP. Please try again."},503);}
 return j({ok:true,key,size:bytes.length,contentType:"application/zip"},201);
}
if(p==="/v1/games/zip"&&req.method==="GET"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 const key=u.searchParams.get("key")||"";
 if(!key.startsWith("html5_game_submissions/")||key.includes("..")||key.includes("\\\\")||key.length>512)return j({error:"INVALID_GAME_ZIP_KEY"},400);
 const own=key.startsWith("html5_game_submissions/"+user.localId+"/");
 const permitted=own||await isDeerGameAdmin(user);
 if(!permitted)return j({error:"FORBIDDEN"},403);
 const object=await env.MEDIA.get(key);if(!object)return j({error:"GAME_ZIP_NOT_FOUND"},404);
 const headers=new Headers(CORS);object.writeHttpMetadata(headers);
 headers.set("Content-Type","application/zip");
 headers.set("Content-Disposition",'attachment; filename="deer-game-submission.zip"');
 headers.set("Cache-Control","private, no-store, max-age=0");
 headers.set("X-Content-Type-Options","nosniff");
 return new Response(object.body,{status:200,headers});
}
// Private KYC documents: never use the public /media route for identity files.
if(p==="/v1/kyc/upload"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 const side=u.searchParams.get("side");if(side!=="front"&&side!=="back")return j({error:"INVALID_KYC_SIDE"},400);
 const mime=(req.headers.get("Content-Type")||"").split(";")[0].trim().toLowerCase();
 const ext={"image/jpeg":"jpg","image/png":"png","image/webp":"webp"}[mime];if(!ext)return j({error:"UNSUPPORTED_IMAGE_TYPE"},415);
 const length=Number(req.headers.get("Content-Length")||0);if(length>8*1024*1024)return j({error:"KYC_IMAGE_TOO_LARGE"},413);
 const bytes=new Uint8Array(await req.arrayBuffer());if(bytes.length<12||bytes.length>8*1024*1024)return j({error:"INVALID_KYC_IMAGE_SIZE"},413);
 const jpeg=bytes[0]===255&&bytes[1]===216&&bytes[2]===255;
 const png=bytes[0]===137&&bytes[1]===80&&bytes[2]===78&&bytes[3]===71;
 const webp=bytes[0]===82&&bytes[1]===73&&bytes[2]===70&&bytes[3]===70&&bytes[8]===87&&bytes[9]===69&&bytes[10]===66&&bytes[11]===80;
 if(!(mime==="image/jpeg"&&jpeg)&&!(mime==="image/png"&&png)&&!(mime==="image/webp"&&webp))return j({error:"IMAGE_CONTENT_TYPE_MISMATCH"},415);
 const key="kyc_documents/"+user.localId+"/"+side+"/"+id()+"."+ext;
 try{await env.MEDIA.put(key,bytes,{httpMetadata:{contentType:mime,cacheControl:"private, no-store"},customMetadata:{ownerUid:user.localId,kind:"kyc",side}});}
 catch(error){console.error("KYC_R2_UPLOAD_FAILED",String(error));return j({error:"KYC_UPLOAD_FAILED"},503);}
 return j({ok:true,key,side,size:bytes.length},201);
}
if(p==="/v1/kyc/file"&&req.method==="GET"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.MEDIA)return j({error:"MEDIA_STORAGE_NOT_CONFIGURED"},503);
 const key=u.searchParams.get("key")||"";
 if(!key.startsWith("kyc_documents/")||key.includes("..")||key.includes("\\\\")||key.length>512)return j({error:"INVALID_KYC_KEY"},400);
 const own=key.startsWith("kyc_documents/"+user.localId+"/");
 let permitted=own;
 if(!permitted){try{permitted=!!(await admin(env,user,["owner","admin","reviewer"]));}catch{return j({error:"ADMIN_AUTH_UNAVAILABLE"},503)}}
 if(!permitted)return j({error:"FORBIDDEN"},403);
 const object=await env.MEDIA.get(key);if(!object)return j({error:"KYC_FILE_NOT_FOUND"},404);
 const headers=new Headers(CORS);object.writeHttpMetadata(headers);headers.set("Cache-Control","private, no-store, max-age=0");headers.set("Pragma","no-cache");headers.set("X-Content-Type-Options","nosniff");headers.set("Content-Disposition","inline");
 return new Response(object.body,{status:200,headers});
}
if(p==="/health"&&req.method==="GET"){let sec=false,db=false;try{const sa=JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON||"null");sec=sa?.project_id==="deer-android-new"&&!!sa?.private_key}catch{}try{await env.DB.prepare("SELECT uid FROM survey_admins LIMIT 1").first();db=true}catch{}return j({service:"DEER Survey Network API",status:sec&&db?"ready":"configuration-error",firebaseSecretConfigured:sec,databaseConfigured:db,mediaStorageConfigured:!!env.MEDIA,adminApiEnabled:true,rewardClaimsEnabled:false,surveyCompletionsEnabled:false,cashPayoutsEnabled:false});}
if(p==="/v1/admin/me"&&req.method==="GET"){try{const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const a=await admin(env,user);if(!a)return j({error:"ADMIN_ACCESS_DENIED"},403);return j({uid:user.localId,role:a.role,status:a.status,permissions:a.role==="owner"?["clients:*","surveys:*","responses:read","payouts:*","admins:*","analytics:read"]:a.role==="admin"?["clients:manage","surveys:manage","responses:read","analytics:read"]:a.role==="reviewer"?["surveys:review","responses:read"]:["payouts:review"]});}catch{return j({error:"ADMIN_AUTH_UNAVAILABLE"},503)}}
if(p.startsWith("/v1/admin/")){const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const a=await admin(env,user);if(!a)return j({error:"ADMIN_ACCESS_DENIED"},403);const owner=a.role==="owner",manager=owner||a.role==="admin",reviewer=manager||a.role==="reviewer",finance=owner||a.role==="finance";
if(p==="/v1/admin/overview"&&req.method==="GET"){if(!reviewer)return j({error:"FORBIDDEN"},403);const q=async(sql)=>((await env.DB.prepare(sql).first())?.n||0);return j({clients:await q("SELECT COUNT(*) n FROM survey_clients"),pendingClients:await q("SELECT COUNT(*) n FROM survey_clients WHERE status='pending'"),surveys:await q("SELECT COUNT(*) n FROM surveys"),pendingSurveys:await q("SELECT COUNT(*) n FROM surveys WHERE status='pending_review'"),responses:await q("SELECT COUNT(*) n FROM survey_responses"),verifiedResponses:await q("SELECT COUNT(*) n FROM survey_responses WHERE status='verified'"),pendingPayouts:await q("SELECT COUNT(*) n FROM survey_payout_requests WHERE status='pending'")});}
if(p==="/v1/admin/clients"&&req.method==="GET"){if(!manager)return j({error:"FORBIDDEN"},403);const r=await env.DB.prepare("SELECT client_id,owner_uid,company_name,contact_email,status,created_at,updated_at FROM survey_clients ORDER BY created_at DESC LIMIT 200").all();return j({clients:r.results||[]});}
let m=p.match(/^\/v1\/admin\/clients\/([^/]+)\/status$/);if(m&&req.method==="POST"){if(!manager)return j({error:"FORBIDDEN"},403);const b=await req.json(),status=b.status;if(!["approved","suspended","rejected","pending"].includes(status))return j({error:"INVALID_STATUS"},400);await env.DB.prepare("UPDATE survey_clients SET status=?,updated_at=? WHERE client_id=?").bind(status,Date.now(),m[1]).run();await audit(env,user.localId,"client_status_changed","client",m[1],{status});return j({ok:true,status});}
if(p==="/v1/admin/surveys"&&req.method==="GET"){if(!reviewer)return j({error:"FORBIDDEN"},403);const r=await env.DB.prepare("SELECT s.*,c.company_name FROM surveys s LEFT JOIN survey_clients c ON c.client_id=s.client_id ORDER BY s.created_at DESC LIMIT 200").all();return j({surveys:r.results||[]});}
m=p.match(/^\/v1\/admin\/surveys\/([^/]+)\/review$/);if(m&&req.method==="POST"){if(!reviewer)return j({error:"FORBIDDEN"},403);const b=await req.json(),status=b.status;if(!["approved","rejected","paused"].includes(status))return j({error:"INVALID_STATUS"},400);const r=await env.DB.prepare("UPDATE surveys SET status=?,updated_at=? WHERE survey_id=? AND status IN ('pending_review','approved','paused')").bind(status,Date.now(),m[1]).run();if(!r.meta?.changes)return j({error:"SURVEY_NOT_FOUND_OR_NOT_REVIEWABLE"},404);await audit(env,user.localId,"survey_reviewed","survey",m[1],{status,reason:String(b.reason||"").slice(0,500)});return j({ok:true,status});}

if(p.startsWith("/v1/admin/payouts/")&&p.endsWith("/details")&&req.method==="GET"){if(!finance)return j({error:"FORBIDDEN"},403);const parts=p.split("/");const payoutId=decodeURIComponent(parts[4]||"");const row=await env.DB.prepare("SELECT payout_id,uid,amount_milli,currency,method,account_holder,account_details_encrypted,status,created_at FROM survey_payout_requests WHERE payout_id=?").bind(payoutId).first();if(!row)return j({error:"PAYOUT_NOT_FOUND"},404);try{const details=await decryptPayout(env,row.account_details_encrypted);await audit(env,user.localId,"payout_details_viewed","payout",row.payout_id);return j({payout:{payoutId:row.payout_id,uid:row.uid,amountMilli:row.amount_milli,currency:row.currency,method:row.method,accountHolder:row.account_holder,bankDetails:details,status:row.status,createdAt:row.created_at}});}catch{return j({error:"PAYOUT_DECRYPTION_FAILED"},503);}}

if(p==="/v1/admin/payouts"&&req.method==="GET"){if(!finance)return j({error:"FORBIDDEN"},403);const r=await env.DB.prepare("SELECT payout_id,uid,amount_milli,currency,method,account_holder,status,created_at,reviewed_at,reviewer_uid FROM survey_payout_requests ORDER BY created_at DESC LIMIT 200").all();return j({payouts:r.results||[]});}
m=p.match(/^\/v1\/admin\/payouts\/([^/]+)\/review$/);if(m&&req.method==="POST"){if(!finance)return j({error:"FORBIDDEN"},403);const b=await req.json(),status=b.status;if(!["approved","paid","rejected"].includes(status))return j({error:"INVALID_STATUS"},400);const row=await env.DB.prepare("SELECT payout_id,uid,amount_milli,status FROM survey_payout_requests WHERE payout_id=?").bind(m[1]).first();if(!row)return j({error:"PAYOUT_NOT_FOUND"},404);if(status==="paid"){if(row.status!=="approved"||typeof b.paymentReference!=="string"||b.paymentReference.trim().length<4)return j({error:"PAYMENT_REFERENCE_REQUIRED",message:"Only confirm after an actual bank transfer; provide its reconciliation reference."},409);const r=await env.DB.prepare("UPDATE survey_payout_requests SET status='paid',reviewed_at=?,reviewer_uid=? WHERE payout_id=? AND status='approved'").bind(Date.now(),user.localId,m[1]).run();if(!r.meta?.changes)return j({error:"PAYOUT_NOT_APPROVED"},409);await audit(env,user.localId,"payout_marked_paid","payout",m[1],{paymentReference:b.paymentReference.trim().slice(0,120)});return j({ok:true,status:"paid"});}if(status==="rejected"){if(!["pending","approved"].includes(row.status))return j({error:"PAYOUT_NOT_REJECTABLE"},409);const now=Date.now();try{const out=await env.DB.batch([env.DB.prepare("UPDATE survey_payout_requests SET status='rejected',reviewed_at=?,reviewer_uid=? WHERE payout_id=? AND status=?").bind(now,user.localId,m[1],row.status),env.DB.prepare("INSERT INTO verified_events(event_id,uid,event_type,source_id,verified_at,consumed_at) SELECT ?,?,'payout_refund',?,?,? WHERE EXISTS(SELECT 1 FROM survey_payout_requests WHERE payout_id=? AND status='rejected' AND reviewed_at=?) ON CONFLICT(event_id) DO NOTHING").bind("payout-refund:"+m[1],row.uid,m[1],now,now,m[1],now),env.DB.prepare("INSERT INTO reward_transactions(transaction_id,uid,event_type,source_id,amount_milli,created_at,metadata_json) SELECT ?,?,'payout_refund',?,?,?,? WHERE EXISTS(SELECT 1 FROM survey_payout_requests WHERE payout_id=? AND status='rejected' AND reviewed_at=?) ON CONFLICT(transaction_id) DO NOTHING").bind("payout-refund:"+m[1],row.uid,m[1],row.amount_milli,now,JSON.stringify({payoutId:m[1]}),m[1],now),env.DB.prepare("INSERT INTO wallets(uid,balance_milli,updated_at) SELECT ?,?,? WHERE changes()=1 ON CONFLICT(uid) DO UPDATE SET balance_milli=wallets.balance_milli+excluded.balance_milli,updated_at=excluded.updated_at").bind(row.uid,row.amount_milli,now)]);if(!out[0]?.meta?.changes)return j({error:"PAYOUT_ALREADY_REVIEWED"},409);}catch{return j({error:"PAYOUT_REFUND_FAILED"},500);}await audit(env,user.localId,"payout_rejected_refunded","payout",m[1]);return j({ok:true,status:"rejected",refunded:true});}const r=await env.DB.prepare("UPDATE survey_payout_requests SET status='approved',reviewed_at=?,reviewer_uid=? WHERE payout_id=? AND status='pending'").bind(Date.now(),user.localId,m[1]).run();if(!r.meta?.changes)return j({error:"PAYOUT_NOT_FOUND_OR_ALREADY_REVIEWED"},404);await audit(env,user.localId,"payout_reviewed","payout",m[1],{status});return j({ok:true,status:"approved"});}
if(p==="/v1/admin/audit"&&req.method==="GET"){if(!owner)return j({error:"OWNER_ONLY"},403);const r=await env.DB.prepare("SELECT audit_id,actor_uid,action,entity_type,entity_id,created_at,details_json FROM survey_audit_log ORDER BY created_at DESC LIMIT 200").all();return j({events:r.results||[]});}

let rm=p.match(/^\/v1\/admin\/responses\/([^/]+)\/review$/);if(rm&&req.method==="POST"){if(!reviewer)return j({error:"FORBIDDEN"},403);let b;try{b=await req.json()}catch{return j({error:"INVALID_JSON"},400)}const status=b.status;if(!["verified","rejected"].includes(status))return j({error:"INVALID_STATUS"},400);const rid=rm[1],now=Date.now();const row=await env.DB.prepare("SELECT response_id,survey_id,uid,reward_milli,status FROM survey_responses WHERE response_id=?").bind(rid).first();if(!row||row.status!=="submitted")return j({error:"RESPONSE_NOT_REVIEWABLE"},409);if(status==="rejected"){const upd=await env.DB.prepare("UPDATE survey_responses SET status='rejected' WHERE response_id=? AND status='submitted'").bind(rid).run();if(!upd.meta?.changes)return j({error:"RESPONSE_ALREADY_REVIEWED"},409);await audit(env,user.localId,"response_rejected","response",rid,{reason:String(b.reason||"").slice(0,500)});return j({ok:true,status:"rejected"});}
 const survey=await env.DB.prepare("SELECT user_reward_milli,max_completions,completed_count,status FROM surveys WHERE survey_id=?").bind(row.survey_id).first();if(!survey||!["approved","paused"].includes(survey.status)||survey.completed_count>=survey.max_completions)return j({error:"SURVEY_CAPACITY_REACHED"},409);const reward=Number(row.reward_milli);if(!Number.isSafeInteger(reward)||reward<0)return j({error:"INVALID_REWARD_LEDGER"},409);
 try{const out=await env.DB.batch([
 env.DB.prepare("UPDATE survey_responses SET status='verified',verified_at=?,reward_milli=? WHERE response_id=? AND status='submitted'").bind(now,reward,rid),
 env.DB.prepare("UPDATE surveys SET completed_count=completed_count+1,updated_at=? WHERE survey_id=? AND EXISTS(SELECT 1 FROM survey_responses WHERE response_id=? AND status='verified' AND verified_at=?)").bind(now,row.survey_id,rid,now),
 env.DB.prepare("INSERT INTO verified_events(event_id,uid,event_type,source_id,verified_at,consumed_at) SELECT ?,?,'survey_reward',?,?,? WHERE EXISTS(SELECT 1 FROM survey_responses WHERE response_id=? AND status='verified' AND verified_at=?) ON CONFLICT(event_id) DO NOTHING").bind("survey:"+rid,row.uid,rid,now,now,rid,now),
 env.DB.prepare("INSERT INTO reward_transactions(transaction_id,uid,event_type,source_id,amount_milli,created_at,metadata_json) SELECT ?,?,'survey_reward',?,?,?,? WHERE EXISTS(SELECT 1 FROM survey_responses WHERE response_id=? AND status='verified' AND verified_at=?) ON CONFLICT(transaction_id) DO NOTHING").bind("survey:"+rid,row.uid,rid,reward,now,JSON.stringify({surveyId:row.survey_id,responseId:rid}),rid,now),
 env.DB.prepare("INSERT INTO wallets(uid,balance_milli,updated_at) SELECT ?,?,? WHERE changes()=1 ON CONFLICT(uid) DO UPDATE SET balance_milli=wallets.balance_milli+excluded.balance_milli,updated_at=excluded.updated_at").bind(row.uid,reward,now)
 ]);if(!out[0]?.meta?.changes)return j({error:"RESPONSE_ALREADY_REVIEWED"},409);}
 catch{return j({error:"REWARD_SETTLEMENT_FAILED"},500);}
 await audit(env,user.localId,"response_verified","response",rid,{rewardMilli:reward,surveyId:row.survey_id});return j({ok:true,status:"verified",rewardMilli:reward});
}

return j({error:"ADMIN_ROUTE_NOT_FOUND"},404);}
if(p==="/v1/rewards/ad-session"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const now=Date.now();
 const cooldown=await env.DB.prepare("SELECT last_rewarded_at FROM ad_cooldowns WHERE uid=?").bind(user.localId).first(),minGap=Number(env.ADMOB_COOLDOWN_MS||1800000);
 if(cooldown&&now-Number(cooldown.last_rewarded_at)<minGap)return j({error:"AD_COOLDOWN",retryAfterMs:minGap-(now-Number(cooldown.last_rewarded_at))},429);
 const pending=await env.DB.prepare("SELECT session_id,expires_at FROM ad_sessions WHERE uid=? AND consumed_at IS NULL AND expires_at>? ORDER BY created_at DESC LIMIT 1").bind(user.localId,now).first();
 if(pending)return j({sessionId:pending.session_id,customData:pending.session_id,userId:user.localId,expiresAt:pending.expires_at,adUnitId:env.ADMOB_REWARDED_UNIT_ID||null});
 const session=id(),expires=now+600000;await env.DB.prepare("INSERT INTO ad_sessions(session_id,uid,created_at,expires_at,consumed_at) VALUES(?,?,?,?,NULL)").bind(session,user.localId,now,expires).run();
 return j({sessionId:session,customData:session,userId:user.localId,expiresAt:expires,adUnitId:env.ADMOB_REWARDED_UNIT_ID||null});
}
if(p==="/admob/ssv"&&req.method==="GET"){
 const url=new URL(req.url),q=url.searchParams;
 // AdMob Console's callback-URL preflight is not a real reward event.
 // Return success for a preflight without a signed transaction, but never credit it.
 // AdMob Console Verify URL sends a fixed synthetic callback. Accept this exact probe only; never credit it.
 if(q.get("ad_unit")==="1234567890"&&q.get("transaction_id")==="123456789"&&q.has("signature")&&q.has("key_id")&&!q.has("user_id")&&!q.has("custom_data")){
  console.log("ADMob_SSV_CONSOLE_PREFLIGHT",JSON.stringify({adUnitProbe:true,transactionProbe:true,rewardCredited:false}));
  return new Response("AdMob SSV verification probe accepted; no reward credited",{status:200,headers:{"Cache-Control":"no-store","Content-Type":"text/plain; charset=utf-8"}});
 }
 if(!q.has("signature")&&!q.has("key_id")){
  return new Response("SSV endpoint reachable; preflight only, no reward credited",{status:200,headers:{"Cache-Control":"no-store","Content-Type":"text/plain; charset=utf-8"}});
 }
 const verified=await verifyAdmobSSV(url,env); console.log("ADMob_SSV_DIAG",JSON.stringify({hasSignature:q.has("signature"),hasKeyId:q.has("key_id"),keyId:q.get("key_id"),signatureLength:(q.get("signature")||"").length,paramNames:[...q.keys()],verified})); if(!verified)return new Response("invalid signature",{status:401});
 const tx=q.get("transaction_id"),session=q.get("custom_data"),uid=q.get("user_id"),adUnit=q.get("ad_unit"),amount=Number(q.get("reward_amount"));
 if(!tx||tx.length>256||!session||session.length>128||!uid||!adUnit||adUnit!==env.ADMOB_REWARDED_UNIT_ID||!Number.isFinite(amount)||amount<=0)return new Response("invalid callback parameters",{status:400});
 const reward=Number(env.ADMOB_REWARD_MILLI||1000);if(!Number.isSafeInteger(reward)||reward<=0)return new Response("reward configuration missing",{status:503});
 const minGap=Number(env.ADMOB_COOLDOWN_MS||1800000);
 const s=await env.DB.prepare("SELECT uid,expires_at,consumed_at FROM ad_sessions WHERE session_id=?").bind(session).first();
 if(!s||s.uid!==uid||s.expires_at<Date.now()||s.consumed_at)return new Response("invalid or expired session",{status:409});
 const now=Date.now();
 try{await env.DB.batch([
 env.DB.prepare("UPDATE ad_sessions SET consumed_at=? WHERE session_id=? AND consumed_at IS NULL AND NOT EXISTS (SELECT 1 FROM ad_cooldowns WHERE uid=? AND last_rewarded_at>?)").bind(now,session,uid,now-minGap),
 env.DB.prepare("INSERT INTO verified_events(event_id,uid,event_type,source_id,verified_at,consumed_at) SELECT ?,?,?,?,?,? WHERE EXISTS (SELECT 1 FROM ad_sessions WHERE session_id=? AND uid=? AND consumed_at=?) ON CONFLICT(event_id) DO NOTHING").bind(tx,uid,"admob_reward",tx,now,now,session,uid,now),
 env.DB.prepare("INSERT INTO reward_transactions(transaction_id,uid,event_type,source_id,amount_milli,created_at,metadata_json) SELECT ?,?,?,?,?,?,? WHERE EXISTS (SELECT 1 FROM ad_sessions WHERE session_id=? AND uid=? AND consumed_at=?) ON CONFLICT(transaction_id) DO NOTHING").bind(tx,uid,"admob_reward",tx,reward,now,JSON.stringify({adUnit,session,rewardAmount:amount,rewardItem:q.get("reward_item")}),session,uid,now),
 env.DB.prepare("INSERT INTO wallets(uid,balance_milli,updated_at) SELECT ?,?,? WHERE changes()=1 ON CONFLICT(uid) DO UPDATE SET balance_milli=wallets.balance_milli+excluded.balance_milli,updated_at=excluded.updated_at").bind(uid,reward,now),
 env.DB.prepare("INSERT INTO ad_cooldowns(uid,last_rewarded_at) SELECT ?,? WHERE EXISTS (SELECT 1 FROM ad_sessions WHERE session_id=? AND uid=? AND consumed_at=?) ON CONFLICT(uid) DO UPDATE SET last_rewarded_at=excluded.last_rewarded_at").bind(uid,now,session,uid,now)
 ]);}catch{return new Response("ledger settlement failed",{status:500});}
 return new Response("OK",{status:200});
}
if(p.startsWith("/v1/surveys/")&&p.endsWith("/start")&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 const sid=decodeURIComponent(p.split("/")[3]||"");
 const survey=await env.DB.prepare("SELECT survey_id,title,description,estimated_minutes,user_reward_milli,currency FROM surveys WHERE survey_id=? AND status='approved' AND completed_count<max_completions").bind(sid).first();
 if(!survey)return j({error:"SURVEY_NOT_AVAILABLE"},404);
 const existing=await env.DB.prepare("SELECT response_id,status FROM survey_responses WHERE survey_id=? AND uid=?").bind(sid,user.localId).first();
 if(existing)return j({responseId:existing.response_id,status:existing.status,error:existing.status==="started"?undefined:"ALREADY_ATTEMPTED"},existing.status==="started"?200:409);
 const responseId=id(),now=Date.now();
 try{await env.DB.prepare("INSERT INTO survey_responses(response_id,survey_id,uid,status,started_at,reward_milli) VALUES(?,?,?,'started',?,?)").bind(responseId,sid,user.localId,now,survey.user_reward_milli).run();}
 catch{return j({error:"SURVEY_ALREADY_STARTED"},409);}
 const qs=await env.DB.prepare("SELECT question_id,position,question_text,question_type,required,config_json FROM survey_questions WHERE survey_id=? ORDER BY position").bind(sid).all();
 return j({responseId,survey,questions:(qs.results||[]).map(x=>({...x,required:!!x.required,config:(()=>{try{return JSON.parse(x.config_json||"{}")}catch{return {}}})()}))},201);
}
if(p.startsWith("/v1/surveys/")&&p.endsWith("/submit")&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 const sid=decodeURIComponent(p.split("/")[3]||"");let b;try{b=await req.json()}catch{return j({error:"INVALID_JSON"},400)}
 const responseId=String(b.responseId||"");if(!responseId||responseId.length>128||!Array.isArray(b.answers)||b.answers.length>40)return j({error:"INVALID_SUBMISSION"},400);
 const response=await env.DB.prepare("SELECT response_id,status FROM survey_responses WHERE response_id=? AND survey_id=? AND uid=?").bind(responseId,sid,user.localId).first();
 if(!response||response.status!=="started")return j({error:"RESPONSE_NOT_OPEN"},409);
 const qs=await env.DB.prepare("SELECT question_id,question_type,required,config_json FROM survey_questions WHERE survey_id=? ORDER BY position").bind(sid).all();
 const questions=qs.results||[],byId=new Map(questions.map(x=>[x.question_id,x]));
 if(b.answers.length!==questions.length)return j({error:"ANSWER_SET_INCOMPLETE"},400);
 const seen=new Set(),normalized=[];
 for(const a of b.answers){if(!a||typeof a.questionId!=="string"||seen.has(a.questionId)||!byId.has(a.questionId))return j({error:"INVALID_ANSWER_SET"},400);seen.add(a.questionId);const q=byId.get(a.questionId),v=a.answer;
 if(q.required&&(v===undefined||v===null||v===""||(Array.isArray(v)&&v.length===0)))return j({error:"REQUIRED_ANSWER_MISSING",questionId:q.question_id},400);
 if(v!==undefined&&v!==null){if(q.question_type==="text"&&(typeof v!=="string"||v.length>4000))return j({error:"INVALID_TEXT_ANSWER"},400);if(q.question_type==="rating"&&(!Number.isInteger(v)||v<1||v>5))return j({error:"INVALID_RATING"},400);if(q.question_type==="yes_no"&&typeof v!=="boolean")return j({error:"INVALID_YES_NO"},400);if(q.question_type==="single_choice"&&typeof v!=="string")return j({error:"INVALID_CHOICE"},400);if(q.question_type==="multiple_choice"&&(!Array.isArray(v)||v.length>30||v.some(x=>typeof x!=="string")))return j({error:"INVALID_CHOICES"},400);}
 normalized.push([id(),responseId,q.question_id,JSON.stringify(v===undefined?null:v),Date.now()]);
 }
 const now=Date.now();
 const stmts=[env.DB.prepare("UPDATE survey_responses SET status='submitted',submitted_at=? WHERE response_id=? AND uid=? AND status='started'").bind(now,responseId,user.localId)];
 for(const a of normalized)stmts.push(env.DB.prepare("INSERT INTO survey_answers(answer_id,response_id,question_id,answer_json,created_at) SELECT ?,?,?,?,? WHERE EXISTS(SELECT 1 FROM survey_responses WHERE response_id=? AND status='submitted' AND submitted_at=?)").bind(a[0],a[1],a[2],a[3],a[4],responseId,now));
 try{const out=await env.DB.batch(stmts);if(!out[0]?.meta?.changes)return j({error:"RESPONSE_ALREADY_SUBMITTED"},409);}catch{return j({error:"SUBMISSION_SAVE_FAILED"},500);}
 return j({ok:true,responseId,status:"submitted",message:"Your answers were submitted for verification. Reward is credited only after approval."});
}



if(p==="/v1/wallet"&&req.method==="GET"){const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const row=await env.DB.prepare("SELECT balance_milli,updated_at FROM wallets WHERE uid=?").bind(user.localId).first();const balanceMilli=Number(row?.balance_milli||0);return j({balanceMilli,balanceCoins:balanceMilli/1000,updatedAt:row?.updated_at||null,currency:"COIN"});}

if(p==="/v1/payouts/bank"&&req.method==="POST"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 if(!env.PAYOUT_ENCRYPTION_KEY)return j({error:"PAYOUT_ENCRYPTION_NOT_CONFIGURED"},503);
 let b;try{b=await req.json()}catch{return j({error:"INVALID_JSON"},400)}
 const amount=Number(b.amountMilli),holder=String(b.accountHolder||"").trim(),bank=String(b.bankName||"").trim(),branch=String(b.branchName||"").trim(),account=String(b.accountNumber||"").replaceAll(" ","");
 if(!Number.isSafeInteger(amount)||amount<10000000||amount>1000000000||holder.length<2||holder.length>120||bank.length<2||bank.length>100||branch.length>100||!/^[A-Za-z0-9-]{6,24}$/.test(account))return j({error:"INVALID_PAYOUT_DETAILS"},400);
 const open=await env.DB.prepare("SELECT payout_id FROM survey_payout_requests WHERE uid=? AND status IN ('pending','approved') LIMIT 1").bind(user.localId).first();if(open)return j({error:"PAYOUT_ALREADY_PENDING",payoutId:open.payout_id},409);
 const payoutId=id(),now=Date.now();let encrypted;try{encrypted=await encryptPayout(env,{bankName:bank,branchName:branch,accountNumber:account,accountHolder:holder,country:"LK"});}catch{return j({error:"PAYOUT_ENCRYPTION_FAILED"},503)}
 try{const out=await env.DB.batch([
 env.DB.prepare("UPDATE wallets SET balance_milli=balance_milli-?,updated_at=? WHERE uid=? AND balance_milli>=?").bind(amount,now,user.localId,amount),
 env.DB.prepare("INSERT INTO survey_payout_requests(payout_id,uid,amount_milli,currency,method,account_holder,account_details_encrypted,status,created_at) SELECT ?,?,?,'LKR','bank_transfer',?,?,'pending',? WHERE changes()=1").bind(payoutId,user.localId,amount,holder,encrypted,now)
 ]);if(!out[0]?.meta?.changes)return j({error:"INSUFFICIENT_WALLET_BALANCE"},409);if(!out[1]?.meta?.changes)return j({error:"PAYOUT_RESERVATION_FAILED"},409);}catch{return j({error:"PAYOUT_REQUEST_FAILED"},500)}
 return j({ok:true,payoutId,amountMilli:amount,currency:"LKR",status:"pending",message:"Funds reserved. Finance review and bank transfer are still required."},201);
}
if(p==="/v1/payouts"&&req.method==="GET"){
 const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);
 const r=await env.DB.prepare("SELECT payout_id,amount_milli,currency,method,status,created_at,reviewed_at FROM survey_payout_requests WHERE uid=? ORDER BY created_at DESC LIMIT 50").bind(user.localId).all();return j({payouts:r.results||[]});
}

if(p==="/v1/surveys"&&req.method==="GET"){const country=(u.searchParams.get("country")||"LK").slice(0,2).toUpperCase();const r=await env.DB.prepare("SELECT survey_id,title,description,audience_country,language,estimated_minutes,user_reward_milli,currency,max_completions-completed_count AS remaining FROM surveys WHERE status='approved' AND audience_country IN (?, 'ALL') AND completed_count<max_completions ORDER BY created_at DESC LIMIT 100").bind(country).all();return j({surveys:r.results||[]});}
if(p==="/v1/client/apply"&&req.method==="POST"){const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const b=await req.json();if(typeof b.companyName!=="string"||b.companyName.trim().length<2||typeof b.contactEmail!=="string"||!/^\S+@\S+\.\S+$/.test(b.contactEmail))return j({error:"INVALID_CLIENT_DETAILS"},400);const existing=await env.DB.prepare("SELECT client_id,status FROM survey_clients WHERE owner_uid=?").bind(user.localId).first();if(existing)return j({clientId:existing.client_id,status:existing.status},200);const cid=id(),now=Date.now();await env.DB.batch([env.DB.prepare("INSERT INTO survey_clients(client_id,owner_uid,company_name,contact_email,status,created_at,updated_at) VALUES(?,?,?,?,'pending',?,?)").bind(cid,user.localId,b.companyName.trim().slice(0,120),b.contactEmail.trim().slice(0,180),now,now),env.DB.prepare("INSERT INTO client_wallets(client_id,balance_milli,updated_at) VALUES(?,0,?)").bind(cid,now)]);return j({clientId:cid,status:"pending"},201);}
if(p==="/v1/client/surveys"&&req.method==="POST"){const user=await auth(req);if(!user)return j({error:"UNAUTHORIZED"},401);const c=await env.DB.prepare("SELECT client_id,status FROM survey_clients WHERE owner_uid=?").bind(user.localId).first();if(!c||c.status!=="approved")return j({error:"CLIENT_NOT_APPROVED"},403);const b=await req.json();const title=String(b.title||"").trim(),desc=String(b.description||"").trim(),minutes=Number(b.estimatedMinutes),price=Number(b.clientPriceMilli),reward=Number(b.userRewardMilli),max=Number(b.maxCompletions);if(title.length<4||minutes<1||minutes>120||!Number.isInteger(price)||price<=0||!Number.isInteger(reward)||reward<0||!Number.isInteger(max)||max<1||!Array.isArray(b.questions)||b.questions.length<1||b.questions.length>40)return j({error:"INVALID_SURVEY"},400);const sid=id(),now=Date.now();const stmts=[env.DB.prepare("INSERT INTO surveys(survey_id,client_id,owner_uid,title,description,audience_country,language,estimated_minutes,client_price_milli,user_reward_milli,currency,max_completions,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,'pending_review',?,?)").bind(sid,c.client_id,user.localId,title.slice(0,160),desc.slice(0,2000),String(b.country||"LK").slice(0,2).toUpperCase(),String(b.language||"en").slice(0,8),minutes,price,reward,String(b.currency||"LKR").slice(0,3).toUpperCase(),max,now,now)];for(let i=0;i<b.questions.length;i++){const q=b.questions[i];if(!q||typeof q.text!=="string"||!["single_choice","multiple_choice","text","rating","yes_no"].includes(q.type))return j({error:"INVALID_QUESTION",index:i},400);stmts.push(env.DB.prepare("INSERT INTO survey_questions(question_id,survey_id,position,question_text,question_type,required,config_json) VALUES(?,?,?,?,?,?,?)").bind(id(),sid,i,q.text.slice(0,1000),q.type,q.required===false?0:1,JSON.stringify(q.config||{})));}await env.DB.batch(stmts);return j({surveyId:sid,status:"pending_review"},201);}
return j({error:"NOT_FOUND"},404);}};