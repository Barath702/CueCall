const https = require('https');

const url = 'https://fonts.googleapis.com/css2?family=Josefin+Sans:wght@400;500;600;700';

const options = {
  headers: {
    // very old android or IE user agent for TTF
    'User-Agent': 'Mozilla/5.0 (Windows NT 6.1; WOW64; Trident/7.0; rv:11.0) like Gecko'
  }
};

https.get(url, options, (res) => {
  let data = '';
  res.on('data', chunk => data += chunk);
  res.on('end', () => console.log(data));
});
