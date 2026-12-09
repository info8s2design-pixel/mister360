from pathlib import Path
p=Path('android/app/src/main/assets/web/index.html')
s=p.read_text()
s=s.replace('<html lang="it">','<html lang="it" class="android-app">')
bridge="""<script>
(()=>{if(!window.AndroidM360)return;document.documentElement.classList.add('android-app');const original=URL.createObjectURL.bind(URL), blobs=new Map();URL.createObjectURL=b=>{let u=original(b);blobs.set(u,b);return u};const click=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){let b=blobs.get(this.href);if(b&&this.download){let name=this.download,r=new FileReader();r.onload=()=>AndroidM360.download(name,b.type||'application/octet-stream',r.result.split(',')[1]);r.readAsDataURL(b);return}return click.call(this)};window.print=()=>AndroidM360.print();try{Object.defineProperty(navigator,'share',{value:async d=>AndroidM360.share(d.text||d.title||'')})}catch{} })();
</script>"""
s=s.replace('<script src="xlsx.js">',bridge+'<script src="xlsx.js">').replace('v0.9.8.9 ·','v1.0.0 Android test ·')
p.write_text(s)
p=Path('android/app/src/main/assets/web/app.js')
s=p.read_text().replace("if('serviceWorker' in navigator)","if(!window.AndroidM360&&'serviceWorker' in navigator)")
p.write_text(s)
