const https = require('https');
const fs = require('fs');

const url = 'https://gwfh.mranftl.com/api/fonts/josefin-sans?subsets=latin';

fs.mkdirSync('app/src/main/res/font', { recursive: true });

function downloadFile(url, dest) {
    return new Promise((resolve, reject) => {
        https.get(url, (res) => {
            const file = fs.createWriteStream(dest);
            res.pipe(file);
            file.on('finish', () => file.close(resolve));
            file.on('error', err => fs.unlink(dest, () => reject(err)));
        }).on('error', reject);
    });
}

https.get(url, (res) => {
  let data = '';
  res.on('data', chunk => data += chunk);
  res.on('end', () => {
    const parsed = JSON.parse(data);
    const variants = parsed.variants.filter(v => v.fontStyle === 'normal');
    
    // Download 400 (regular), 500 (medium), 600 (semibold), 700 (bold)
    const needed = ['400', '500', '600', '700'];
    
    const downloads = [];
    
    variants.forEach(v => {
        if (needed.includes(v.fontWeight) || (v.id === 'regular' && needed.includes('400'))) {
            let name = 'josefinsans_regular';
            if (v.fontWeight === '500') name = 'josefinsans_medium';
            if (v.fontWeight === '600') name = 'josefinsans_semibold';
            if (v.fontWeight === '700') name = 'josefinsans_bold';
            
            console.log(`Downloading ${name}.ttf...`);
            downloads.push(downloadFile(v.ttf, `app/src/main/res/font/${name}.ttf`));
        }
    });

    Promise.all(downloads).then(() => {
        console.log('All fonts downloaded!');
    }).catch(console.error);
  });
});
